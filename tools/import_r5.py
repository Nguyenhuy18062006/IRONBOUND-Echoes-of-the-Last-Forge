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
    "enemy.clockwork_guard": ("idle", "move", "attack", "hurt", "defeat"),
    "enemy.jailer": ("idle", "move", "attack", "hurt", "defeat"),
    "npc.camp": ("npc.blacksmith", "npc.merchant", "npc.archivist", "npc.guard"),
    "vfx.combat": ("hammer_impact", "dodge_dust"),
}

for hero in ("runebound", "rogue", "gadgeteer"):
    ACTORS[f"hero.{hero}/native"] = ("idle", "run", "primary_attack", "secondary",
                                      "guard_parry_sequence", "dodge", "hurt", "defeat")
ACTORS["hero.rogue/support_native"] = ("reload",)

CELLS = {
    "prop.quest_board": ("cell_0",),
    "prop.cabinet": ("cell_0",),
    "prop.gate": ("closed",),
    "prop.campfire": ("lit",),
    "dungeon.container": ("crate_closed", "barrel_closed", "chest_closed", "chest_open"),
    "dungeon.mechanism": ("lever",),
    "dungeon.trap": ("spike_retracted",),
    "dungeon.grate": ("iron_grate",),
    "item.lore": ("journal", "blueprint", "valdren_crest", "ember_fragment"),
    "environment.foreground": ("camp", "dungeon"),
    "environment.atmosphere": ("camp", "dungeon"),
    "vfx.source.combat_clean": ("blade_slash", "bullet_tracer", "flask_splash"),
    "vfx.source.support": ("flask_projectile",),
    "ui.main_menu.background": ("cell_0",),
    "ui.class_selection.background": ("cell_0",),
    "ui.forge.background": ("cell_0",),
    "ui.logo": ("cell_0",),
    "ui.screen_border": ("cell_0",),
    "ui.buttons": ("normal", "selected", "disabled"),
    "ui.panel": ("cell_0",),
    "ui.meter": ("cell_0",),
    "ui.hero_portraits": ("smith_portrait", "runebound_portrait", "rogue_portrait", "gadgeteer_portrait"),
    "ui.portrait_frame": ("cell_0",),
    "ui.symbols": ("quest",),
    "ui.slots": ("normal", "selected", "disabled"),
}

AUDIO_EVENTS = ("combat.hit.hammer", "combat.dodge", "combat.guard", "combat.parry",
                "combat.hurt", "death.commit", "ui.select", "ui.error", "combat.attack.sword",
                "combat.cast.gun", "combat.reload", "combat.cast.flask", "combat.hit.flask")

SCENE_COMPLETIONS = {
    "dungeon_entry": ("entry_clear", None),
    "holding_hall": ("hall_clear_and_key", "key_chest"),
    "forest_entry": ("forest_entry_clear_and_roots_cleared", "root_gate"),
    "forest_relay_path": ("relay_activated_and_path_clear", "relay"),
    "forest_glasshouse": ("glasshouse_clear", None),
    "mine_entry": ("mine_entry_clear", None),
    "mine_pressure_hall": ("pressure_regulated_and_hall_clear", "pressure_valve"),
    "mine_cooling_station": ("cooling_station_clear", None),
    "city_street": ("city_street_clear", None),
    "city_workshop": ("city_workshop_clear_and_console_active", "terminal1"),
    "memory_archive": ("archive_clear", None),
    "last_forge_entry": ("last_forge_entry_clear_and_approach_unlocked", "pressure_valve"),
    "last_forge_defense": ("defense_clear_and_relay_disabled", "defense_console"),
    "ember_core_arena": ("final_guardian_defeated", None),
}

INTERACTION_FLAGS = {
    "activate_secret": "secret_lever_active",
    "collect_ember": "jailer_defeated_and_ember_collected",
    "collect_core_coordinates": "grove_sentinel_defeated_and_coordinates_collected",
    "collect_energy_key": "furnace_overseer_defeated_and_energy_key_collected",
    "activate_memory_pod": "memory_pod_active",
    "decode_full_memory": "memory_console_decoded",
    "project_memory": "memory_projector_active",
    "open_lore_chest": None,
    "clear_roots": None,
    "activate_relay": None,
    "regulate_pressure": None,
    "activate_memory_console": None,
    "unlock_forge_approach": None,
    "disable_defense_relay": None,
    "open_supply_chest": None,
}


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
            frame = rgba.crop((origin_x, origin_y, origin_x + w, origin_y + h))
            if any(cell.get("cleanDefenseAlpha", False) for cell in cells[rect]):
                frame = clean_defense_alpha(frame)
            atlas.paste(frame, (out_x, out_y))
            for cell in cells[rect]:
                cell.pop("cleanDefenseAlpha", None)
                cell["rectPx"] = [out_x, out_y, w, h]
        atlas.save(target, optimize=True)


def clean_defense_alpha(frame):
    # Xóa lớp alpha nền mỏng của Rogue và mảnh rời từ hàng kề. Giữ phần nối với thân và vũ khí.
    w, h = frame.size
    alpha = bytearray(frame.getchannel("A").point(lambda value: 0 if value <= 16 else value).tobytes())
    seen = bytearray(w * h)
    for edge in (range(w * 4), range(w * (h - 4), w * h)):
        for start in edge:
            if seen[start] or not alpha[start]:
                continue
            stack, component = [start], []
            seen[start] = 1
            while stack:
                current = stack.pop()
                component.append(current)
                x = current % w
                neighbors = (current - 1 if x > 0 else -1, current + 1 if x < w - 1 else -1,
                             current - w, current + w)
                for offset in neighbors:
                    if 0 <= offset < len(alpha) and alpha[offset] and not seen[offset]:
                        seen[offset] = 1
                        stack.append(offset)
            if len(component) <= w * 4 and (max(component) < w * 8 or min(component) >= w * (h - 8)):
                for offset in component:
                    alpha[offset] = 0
    frame.putalpha(Image.frombytes("L", (w, h), bytes(alpha)))
    return frame


def stage_audio(source):
    audio = read(source / "audio/Audio_Manifest.json")
    scenes = audio["sceneBindings"]
    events = {event: audio["eventBindings"][event]["track"] for event in AUDIO_EVENTS}
    for attack, binding in audio["enemyAttackBindings"].items():
        for stage in ("active", "telegraph"):
            if binding.get(stage):
                events[attack + "." + stage] = binding[stage]
    for ability, binding in audio["classAbilityBindings"].items():
        events[ability] = binding["cast"]
    for weapon in ("bow", "magic"):
        event = "combat.cast." + weapon
        events[event] = audio["eventBindings"][event]["track"]
    for event in ("rune.fire", "rune.frost", "rune.lightning", "rune.earth", "forge.success", "forge.fail_safe"):
        events[event] = audio["eventBindings"][event]["track"]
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


def stage_heroes(source, manifest):
    progression = read(source / "contracts/IRONBOUND_Item_Progression_Manifest_R4_Snapshot.json")
    items = {item["id"]: item for item in progression["items"]}
    definitions = {hero["id"]: hero for hero in progression["heroRoster"]["heroDefinitions"]}
    player = progression["player"]
    heroes = []
    for hero_id in manifest["onboarding"]["classIds"]:
        hero = definitions[hero_id]
        weapon = items[hero["starterWeapon"]]
        equipped = dict(player["startingEquipped"], weapon=weapon["id"])
        base_stats = dict(player["baseStats"], **hero["baseStatOverrides"])
        stats = dict(base_stats)
        for item_id in equipped.values():
            for stat, value in items[item_id]["stats"].items():
                stats[stat] = stats.get(stat, 0) + value
        heroes.append({
            **{key: hero[key] for key in ("id", "name", "roleVi", "strength", "weakness", "primaryAttack", "abilities")},
            "stats": stats,
            "baseStats": base_stats,
            "weapon": {key: weapon[key] for key in ("id", "nameVi", "weaponSchool")},
            "resource": hero.get("resource", {}),
        })
    return heroes


def stage(source):
    manifest = read(source / "runtime/R5_RUNTIME_ASSET_MANIFEST.json")
    migration = read(source / "runtime/R5_MIGRATION_MAP.json")
    art = read(source / "R5_Art_Manifest.json")
    chapters = [read(source / f"contracts/IRONBOUND_{name}_Asset_Manifest.json")
                for name in ("MVP", "Ch2", "Ch3", "Ch4", "Ch5")]
    rooms = [scene for chapter in chapters for scene in chapter["scenes"]]
    scene_ids = {scene["id"] for scene in rooms}
    enemy_ids = {spawn["asset"] for scene in rooms for spawn in scene["enemySpawns"]}
    actor_actions = dict(ACTORS)
    for group, descriptor in manifest["groups"].items():
        skills = tuple(action for action in descriptor.get("actions", {}) if action.startswith("class."))
        if skills:
            actor_actions[group] = actor_actions.get(group, ()) + skills
        if group.split("/")[-1] in ("shared_attack", "shared_defense"):
            actor_actions[group] = tuple(descriptor["actions"])
    actor_actions.update({enemy: tuple(manifest["groups"][enemy]["actions"]) for enemy in sorted(enemy_ids) if enemy not in ACTORS})
    cells_by_group = {group: set(cells) for group, cells in CELLS.items()}
    cells_by_group["ui.class_skills"] = set(manifest["groups"]["ui.class_skills"]["cells"])
    cells_by_group["vfx.source.combat_clean"].add("pressure_mine")
    cells_by_group["vfx.source.support"].add("cool_mist")
    cells_by_group["vfx.source.combat_clean"].update(("arrow_projectile", "magic_bolt"))
    cells_by_group["vfx.source.combat_clean"].update(("fire_cone", "ice_burst", "lightning_arc", "shield_arc"))
    for scene in rooms:
        for prop in scene["props"] + scene.get("afterClear", []):
            asset = prop["asset"]
            if asset in migration["npcBindings"] or asset in {"prop.forge", "prop.merchant_stall"}:
                continue
            if asset == "prop.gate" and prop.get("cell") == "open":
                continue
            cells_by_group.setdefault(asset, set()).add(prop.get("cell", "cell_0"))
        for layer in ("foreground", "atmosphere"):
            binding = manifest["scenes"][scene["id"]]["layerPlan"][layer]
            cells_by_group.setdefault(binding["assetId"], set()).add(binding["cell"])
    cells_by_group["prop.ember_core"] = {"unstable", *(choice["coreCell"] for choice in chapters[-1]["endingChoice"]["choices"])}
    cells_by_group["prop.training_target"] = {"dummy", "dummy_marked", "archery_target"}
    for binding in manifest["itemIconBindings"].values():
        icon = binding["icon"]
        cells_by_group.setdefault(icon["assetId"], set()).add(icon["cell"])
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

    def cell(record, reviewed_defense=False):
        if record["status"] == "DO_NOT_AUTO_BIND_SEMANTIC_QA" and not reviewed_defense:
            raise ValueError(f"Khung chưa được duyệt: {record}")
        texture = record["texture"]
        exported = {key: record[key] for key in ("texture", "rectPx", "pivotPx", "alphaBounds64Px")}
        if reviewed_defense:
            exported["cleanDefenseAlpha"] = True
        referenced.setdefault(texture, {}).setdefault(tuple(record["rectPx"]), []).append(exported)
        return exported

    groups = {}
    for name, actions in actor_actions.items():
        group = manifest["groups"][name]
        clips = {}
        for action in actions:
            clip = group["actions"][action]
            clips[action] = {"loop": clip["loop"], "frames": [cell(frame, name.endswith("/shared_defense")) for frame in clip["frames"]]}
        groups[name] = {"nativeFacing": group.get("nativeFacing", "right"), "actions": clips}
    for name, cells in cells_by_group.items():
        group = manifest["groups"][name]
        groups[name] = {"cells": {key: cell(group["cells"][key]) for key in sorted(cells)}}
    OUTPUT.joinpath("textures").mkdir(parents=True, exist_ok=True)
    for texture, cells in referenced.items():
        original = (source / manifest["textures"][texture]["path"]).resolve(strict=True)
        if not original.is_relative_to(source):
            raise ValueError(original)
        target = OUTPUT / "textures" / original.name
        pack_cells(original, target, cells)
        textures[texture] = target.relative_to(OUTPUT).as_posix()

    scenes = {name: manifest["scenes"][name] for name in sorted(scene_ids)}
    for scene in scenes.values():
        scene.pop("logicContract")
    backgrounds = {scene["background"] for scene in scenes.values()}
    cinematic = read(source / "contracts/IRONBOUND_Cinematic_Manifest_R4_Snapshot.json")
    rules = read(source / "contracts/IRONBOUND_Item_Progression_Manifest_R4_Snapshot.json")
    sequences = {value["id"]: value for value in cinematic["sequences"]}
    cinematic_assets = {choice["cutscene"] for choice in chapters[-1]["endingChoice"]["choices"]}
    for sequence in sequences.values():
        for profile in sequence.get("profiles", {"shared": sequence}).values():
            for shot in profile["shots"]:
                asset = shot["asset"]
                (backgrounds if asset in manifest["backgrounds"] else cinematic_assets).add(asset)
    data = {
        "artVersion": manifest["artVersion"],
        "textures": textures,
        "groups": groups,
        "backgrounds": {name: copy(manifest["backgrounds"][name]["path"], "backgrounds")
                        for name in sorted(backgrounds)},
        "scenes": scenes,
        "npcBindings": migration["npcBindings"],
        "menu": art["uiLayoutContract"]["mainMenu"],
        "classSelection": art["uiLayoutContract"]["classSelection"],
        "heroes": stage_heroes(source, manifest),
        "cinematics": sequences,
        "campaign": {
            "startingGold": rules["player"]["startingWallet"],
            "startingItems": rules["player"]["startingItems"],
            "startingEquipped": rules["player"]["startingEquipped"],
            "items": {item["id"]: {key: value for key, value in item.items() if key not in {"sourceArtPath", "alternateIcon", "iconStatus", "icon"}}
                      for item in rules["items"]},
            "itemIcons": {name: binding["icon"] for name, binding in manifest["itemIconBindings"].items()},
            "rarities": rules["rarities"],
            "itemEffects": {effect["id"]: effect for effect in rules["effects"]},
            "shop": rules["progression"]["shop"],
            "chapterRewards": rules["progression"]["chapterRewards"],
            "recipes": rules["recipes"],
            "forgeRisk": {**rules["forgingRisk"]["progressionRules"], "refinement": rules["forgingRisk"]["refinement"]},
            "sharedProfiles": rules["sharedGearSystem"]["combatProfiles"],
            "runes": rules["runeSystem"],
            "forgeBoss": rules["bossForgeProgression"],
            "durability": rules["durabilitySystem"],
            "death": rules["deathSystem"],
            "rooms": rooms,
            "sceneCompletions": {scene: {"flag": flag, "prop": prop} for scene, (flag, prop) in SCENE_COMPLETIONS.items()},
            "interactionFlags": INTERACTION_FLAGS,
            "chapterEntrances": [chapter["entryTransition"] for chapter in chapters[1:]],
            "gates": {gate["targetScene"]: gate for gate in rules["levelProgression"]["levelGates"]["gates"]},
            "bounties": rules["levelProgression"]["bountySystem"],
            "ending": chapters[-1]["endingChoice"],
            "epilogues": rules["narrativeIntegration"]["epilogueByEnding"],
            "enemies": {x["enemyAssetId"]: x for x in rules["difficultyDesign"]["enemyProfiles"] if x["enemyAssetId"] in enemy_ids},
            "enemyXp": {x["enemyAssetId"]: x["xp"] for x in rules["levelProgression"]["enemyXp"] if x["enemyAssetId"] in enemy_ids},
            "objectiveXp": {x["triggerFlag"]: x for x in rules["levelProgression"]["objectiveXp"]},
            "interactions": {x["interaction"]: x for x in rules["questCompatibility"]["interactionGrants"]},
            "missions": {x["sceneId"]: x for x in rules["missionSystem"]["missionCatalog"] if x["sceneId"] in scene_ids},
            "companionQuests": rules["missionSystem"]["companionQuestCatalog"],
        },
        "stills": {name: copy(manifest["cinematicStills"][name]["path"], "cinematics")
                   for name in sorted(cinematic_assets)},
        "windowIcons": [copy(path, "icons") for path in manifest["appIdentity"]["pngPaths"].values()],
        "audio": stage_audio(source),
    }
    (OUTPUT / "assets.json").write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"{manifest['artVersion']}: {len(groups)} nhóm, {len(textures)} texture nhóm, {len(backgrounds)} nền")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path, nargs="?", default=DEFAULT_SOURCE)
    stage(parser.parse_args().source.resolve(strict=True))
