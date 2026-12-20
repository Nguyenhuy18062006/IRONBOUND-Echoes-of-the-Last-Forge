"""Xuất phần tài nguyên R5 hiện được client gọi, từ bộ bàn giao đã xác minh."""

import argparse
import json
import shutil
from pathlib import Path
from PIL import Image


ROOT = Path(__file__).resolve().parents[1]
DEFAULT_SOURCE = ROOT / "frontend/art-source/release-r5/IRONBOUND_R5_1_0_HANDOFF"
ASSETS = ROOT / "frontend/assets"
OUTPUT = ASSETS / "r5"

ACTORS = {
    "hero.smith/native": ("idle", "run", "primary_attack", "secondary", "dodge", "hurt", "defeat"),
    "hero.smith/special_native": ("guard_sequence", "parry_counter"),
    "hero.smith/support_native": ("heavy_charge_sequence",),
    "enemy.rat": ("move", "attack", "hurt", "defeat"),
    "npc.camp": ("npc.blacksmith", "npc.merchant", "npc.archivist", "npc.guard"),
    "vfx.combat": ("hammer_impact", "dodge_dust"),
}

CELLS = {
    "prop.quest_board": ("cell_0",),
    "prop.cabinet": ("cell_0",),
    "prop.gate": ("closed",),
    "prop.campfire": ("lit",),
    "dungeon.container": ("crate_closed", "barrel_closed"),
    "item.lore": ("journal",),
    "environment.foreground": ("camp", "dungeon"),
    "environment.atmosphere": ("camp", "dungeon"),
    "ui.main_menu.background": ("cell_0",),
    "ui.logo": ("cell_0",),
    "ui.screen_border": ("cell_0",),
    "ui.buttons": ("normal", "selected", "disabled"),
    "ui.panel": ("cell_0",),
    "ui.meter": ("cell_0",),
    "ui.hero_portraits": ("smith_portrait",),
    "ui.portrait_frame": ("cell_0",),
    "ui.symbols": ("quest",),
}

AUDIO_EVENTS = ("combat.hit.hammer", "combat.dodge", "combat.guard", "combat.parry",
                "combat.hurt", "death.commit", "ui.select", "ui.error")


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def pack_cells(source, target, cells):
    """Lưu đúng các ô đang dùng, giữ RGBA và khoảng cách giữa ô trên atlas."""
    placements = {}
    width = max(max(rect[2] for rect in cells) + 4, 1536)
    x = y = 2
    row_height = used_width = 0
    for rect in sorted(cells, key=lambda rect: (-rect[3], -rect[2], rect[1], rect[0])):
        w, h = rect[2:]
        if x + w + 2 > width:
            x = 2
            y += row_height + 2
            row_height = 0
        placements[rect] = (x, y)
        used_width = max(used_width, x + w + 2)
        row_height = max(row_height, h)
        x += w + 2
    with Image.open(source) as image:
        rgba = image.convert("RGBA")
        if len(placements) == 1 and next(iter(placements)) == (0, 0, image.width, image.height):
            shutil.copyfile(source, target)
            return
        atlas = Image.new("RGBA", (used_width, y + row_height + 2))
        for rect, (out_x, out_y) in placements.items():
            origin_x, origin_y, w, h = rect
            atlas.paste(rgba.crop((origin_x, origin_y, origin_x + w, origin_y + h)), (out_x, out_y))
            for cell in cells[rect]:
                cell["rectPx"] = [out_x, out_y, w, h]
        atlas.save(target, optimize=True)


def stage_audio(source):
    audio = read(source / "audio/Audio_Manifest.json")
    scenes = {scene: audio["sceneBindings"][scene] for scene in ("camp", "chapter_I")}
    events = {event: audio["eventBindings"][event]["track"] for event in AUDIO_EVENTS}
    events["rat.lunge"] = audio["enemyAttackBindings"]["rat.lunge"]["active"]
    tracks = {}
    for track in sorted(set(events.values()) | {key for scene in scenes.values() for key in scene.values()}):
        record = audio["tracks"][track]
        original = (source / record["path"]).resolve(strict=True)
        if not original.is_relative_to(source):
            raise ValueError(original)
        path = record["path"]
        existing = ASSETS / path
        if not existing.is_file() or existing.read_bytes() != original.read_bytes():
            path = "r5/" + path
            target = ASSETS / path
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(original, target)
        tracks[track] = {"path": path, "bus": record["bus"]}
    return {"tracks": tracks, "scenes": scenes, "events": events, "buses": audio["busDefaultsDb"],
            "crossfadeSeconds": audio["crossfadeSeconds"]}


def stage(source):
    manifest = read(source / "runtime/R5_RUNTIME_ASSET_MANIFEST.json")
    migration = read(source / "runtime/R5_MIGRATION_MAP.json")
    art = read(source / "R5_Art_Manifest.json")
    textures = {}
    referenced = {}

    def copy(path, folder):
        source_file = (source / path).resolve(strict=True)
        if not source_file.is_relative_to(source):
            raise ValueError(path)
        target = OUTPUT / folder / source_file.name
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source_file, target)
        return target.relative_to(OUTPUT).as_posix()

    def cell(record):
        if record["status"] == "DO_NOT_AUTO_BIND_SEMANTIC_QA":
            raise ValueError(f"Khung chưa được duyệt: {record}")
        texture = record["texture"]
        exported = {key: record[key] for key in ("texture", "rectPx", "pivotPx", "alphaBounds64Px")}
        referenced.setdefault(texture, {}).setdefault(tuple(record["rectPx"]), []).append(exported)
        return exported

    groups = {}
    for name, actions in ACTORS.items():
        group = manifest["groups"][name]
        clips = {}
        for action in actions:
            clip = group["actions"][action]
            clips[action] = {"loop": clip["loop"], "frames": [cell(frame) for frame in clip["frames"]]}
        groups[name] = {"nativeFacing": group.get("nativeFacing", "right"), "actions": clips}
    for name, cells in CELLS.items():
        group = manifest["groups"][name]
        groups[name] = {"cells": {key: cell(group["cells"][key]) for key in cells}}
    OUTPUT.joinpath("textures").mkdir(parents=True, exist_ok=True)
    for texture, cells in referenced.items():
        original = (source / manifest["textures"][texture]["path"]).resolve(strict=True)
        if not original.is_relative_to(source):
            raise ValueError(original)
        target = OUTPUT / "textures" / original.name
        pack_cells(original, target, cells)
        textures[texture] = target.relative_to(OUTPUT).as_posix()

    scenes = {name: manifest["scenes"][name] for name in ("camp", "dungeon_entry")}
    for scene in scenes.values():
        scene.pop("logicContract")
    backgrounds = {scene["background"] for scene in scenes.values()}
    data = {
        "artVersion": manifest["artVersion"],
        "textures": textures,
        "groups": groups,
        "backgrounds": {name: copy(manifest["backgrounds"][name]["path"], "backgrounds")
                        for name in sorted(backgrounds)},
        "scenes": scenes,
        "npcBindings": migration["npcBindings"],
        "menu": art["uiLayoutContract"]["mainMenu"],
        "windowIcons": [copy(path, "icons") for path in manifest["appIdentity"]["pngPaths"].values()],
        "audio": stage_audio(source),
    }
    (OUTPUT / "assets.json").write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"{manifest['artVersion']}: {len(groups)} nhóm, {len(textures)} texture nhóm, {len(backgrounds)} nền")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path, nargs="?", default=DEFAULT_SOURCE)
    stage(parser.parse_args().source.resolve(strict=True))
