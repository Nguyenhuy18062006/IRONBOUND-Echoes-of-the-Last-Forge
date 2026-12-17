"""Kiểm tra bộ nguồn R4 và xuất tài nguyên cho lát cắt khám phá."""

import hashlib
import json
import shutil
import sys
import unicodedata
import wave
import zipfile
from collections import Counter
from pathlib import Path
from xml.etree import ElementTree

from PIL import Image, ImageDraw, ImageFont, ImageOps


PROJECT = Path(__file__).resolve().parents[1]
SOURCE = PROJECT / "frontend/art-source/release-r4/IRONBOUND - Echoes of the Last Forge - Pixel Art Assets"
RUNTIME = PROJECT / "frontend/assets"
CHAPTERS = [SOURCE / "IRONBOUND_MVP_Asset_Manifest.json"]
CHAPTERS += [SOURCE / f"IRONBOUND_Ch{chapter}_Asset_Manifest.json" for chapter in range(2, 6)]
CINEMATIC = SOURCE / "IRONBOUND_Cinematic_Manifest.json"
PROGRESSION = SOURCE / "IRONBOUND_Item_Progression_Manifest.json"
CANONICAL_ORDER = [path.name for path in (*CHAPTERS, CINEMATIC, PROGRESSION)]
DESIGN_REVISION = "2.4.0-r4-runtime-art-audio"


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def asset_records(value):
    if isinstance(value, dict):
        if "path" in value and isinstance(value["path"], str):
            yield value
        for child in value.values():
            yield from asset_records(child)
    elif isinstance(value, list):
        for child in value:
            yield from asset_records(child)


def audit():
    issues = set()
    files = sorted(path for path in SOURCE.rglob("*") if path.is_file())
    images = {}
    for path in files:
        relative = path.relative_to(SOURCE).as_posix()
        if path.suffix == ".png":
            with Image.open(path) as image:
                image.load()
                images[relative] = (image.size, image.mode, image.convert("RGBA").getchannel("A").getextrema())
        elif path.suffix == ".wav":
            with wave.open(str(path)) as audio:
                if audio.getnframes() <= 0:
                    issues.add(f"WAV rỗng: {relative}")
        elif path.suffix == ".docx":
            with zipfile.ZipFile(path) as document:
                xml = ElementTree.fromstring(document.read("word/document.xml"))
                print(f"{path.name}: {sum(node.tag.endswith('}p') for node in xml.iter())} đoạn")
        elif path.suffix == ".md":
            print(f"{path.name}: {len(path.read_text(encoding='utf-8-sig').splitlines())} dòng")

    paths = set()
    for path in sorted(SOURCE.rglob("*.json")):
        data = read_json(path)
        for record in asset_records(data):
            name = record["path"]
            source = SOURCE / name
            if not source.is_file():
                issues.add(f"{path.name}: thiếu {name}")
                continue
            paths.add(name)
            if "sha256" in record:
                if hashlib.sha256(source.read_bytes()).hexdigest() != record["sha256"]:
                    issues.add(f"{path.name}: sai SHA-256 {name}")
            if name in images and "width" in record and "height" in record:
                expected = (record["width"], record["height"])
                if images[name][0] != expected:
                    issues.add(f"{path.name}: {name} có {images[name][0]}, khai báo {expected}")
    chapter_documents = [read_json(path) for path in CHAPTERS]
    scene_ids = {scene["id"] for chapter in chapter_documents for scene in chapter["scenes"]}
    asset_ids = {asset_id for chapter in chapter_documents for asset_id in chapter["assets"]}
    for chapter in chapter_documents:
        for scene in chapter["scenes"]:
            scene_assets = [scene.get("background")]
            for group in ("props", "enemySpawns"):
                scene_assets.extend(entry.get("asset") for entry in scene.get(group, []))
            for asset_id in scene_assets:
                if asset_id and asset_id not in asset_ids:
                    issues.add(f"{scene['id']}: thiếu ID asset {asset_id}")
            for exit in scene.get("exits", []):
                if exit["target"] not in scene_ids:
                    issues.add(f"{scene['id']}: thiếu đích chuyển cảnh {exit['target']}")

    progression = read_json(PROGRESSION)
    index = read_json(SOURCE / "IRONBOUND_Asset_Index.json")
    if index["extendedLoadOrder"] != CANONICAL_ORDER or progression["canonicalManifestOrder"] != CANONICAL_ORDER:
        issues.add("Thứ tự manifest lệch khỏi chuỗi MVP, chương II–V, cinematic và gameplay.")
    if progression["designRevision"] != DESIGN_REVISION:
        issues.add(f"Phiên bản gameplay khác {DESIGN_REVISION}.")
    missions = progression["missionSystem"]
    for mission in missions["missionCatalog"]:
        if mission["sceneId"] not in scene_ids:
            issues.add(f"{mission['id']}: thiếu scene {mission['sceneId']}")
    print("Cảnh, nhiệm vụ cảnh, nhiệm vụ đồng hành, vật phẩm, công thức:",
          len(scene_ids), len(missions["missionCatalog"]), len(missions["companionQuestCatalog"]),
          len(progression["items"]), len(progression["recipes"]))
    print("Tệp trong bộ nhập:", dict(sorted(Counter(path.suffix for path in files).items())))
    print("Mode PNG:", dict(Counter(mode for _, mode, _ in images.values())))
    print("PNG có alpha < 255:", sum(alpha[0] < 255 for _, _, alpha in images.values()))
    print("Đường dẫn manifest tồn tại:", len(paths))
    for issue in sorted(issues):
        print(issue)
    print("Số sai lệch:", len(issues))
    return not issues


def stage_scene():
    mvp = read_json(CHAPTERS[0])
    scenes = [scene for scene in mvp["scenes"] if scene["id"] in ("camp", "dungeon_entry")]
    asset_ids = {"hero.idle", "hero.run", "hero.dodge", "hero.attack", "hero.guard_parry_heavy",
                 "hero.hurt_defeat", "vfx.combat"}
    for scene in scenes:
        asset_ids.add(scene["background"])
        asset_ids.update(prop["asset"] for prop in scene["props"])
        asset_ids.update(spawn["asset"] for spawn in scene["enemySpawns"])

    output = RUNTIME / "exploration"
    output.mkdir(parents=True, exist_ok=True)
    menu = SOURCE / "7. UI & HUD Design System/IRONBOUND_Dark_Forge_Menu_Background.png"
    with Image.open(menu) as image:
        ImageOps.fit(image.convert("RGB"), (960, 540), Image.Resampling.LANCZOS).save(output / "main-menu.png")
    assets = {}
    for asset_id in sorted(asset_ids):
        record = dict(mvp["assets"][asset_id])
        source = SOURCE / record["path"]
        target = output / (asset_id.replace(".", "-") + ".png")
        with Image.open(source) as image:
            expected = record["width"], record["height"]
            if image.size != expected:
                raise ValueError(f"{asset_id}: {image.size} khác {expected}")
        shutil.copyfile(source, target)
        record["path"] = target.relative_to(RUNTIME).as_posix()
        assets[asset_id] = record
    progression = read_json(PROGRESSION)
    smith = next(hero for hero in progression["heroRoster"]["heroDefinitions"] if hero["id"] == "hero.smith")
    stats = dict(progression["player"]["baseStats"])
    items = {item["id"]: item for item in progression["items"]}
    for equipped in progression["player"]["startingEquipped"].values():
        for stat, value in items[equipped].get("stats", {}).items():
            stats[stat] = stats.get(stat, 0) + value
    combat = progression["difficultyDesign"]
    rat = next(enemy for enemy in combat["enemyProfiles"] if enemy["enemyAssetId"] == "enemy.rat")
    levels = progression["levelProgression"]
    rat_xp = next(reward["xp"] for reward in levels["enemyXp"] if reward["enemyAssetId"] == "enemy.rat")
    for scene in scenes:
        for spawn in scene["enemySpawns"]:
            foot_x, foot_y = spawn["foot"]
            spawn["id"] = f"{scene['id']}/{spawn['asset']}/{foot_x},{foot_y}"
    mission = next(m for m in progression["missionSystem"]["missionCatalog"] if m["sceneId"] == "camp")
    audio = read_json(SOURCE / "audio/Audio_Manifest.json")
    audio_paths = ["audio/music/music_camp.ogg", "audio/ambience/amb_camp.ogg"]
    sfx = {event: audio["tracks"][audio["eventBindings"][event]["track"]]
           for event in ("combat.hit.hammer", "combat.guard", "combat.dodge", "combat.hurt", "combat.parry",
                         "death.commit")}
    sfx["rat.lunge"] = audio["tracks"][audio["enemyAttackBindings"]["rat.lunge"]["active"]]
    for path in audio_paths + sorted({effect["path"] for effect in sfx.values()}):
        target = RUNTIME / path
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(SOURCE / path, target)
    data = {
        "designRevision": progression["designRevision"],
        "manifestOrder": CANONICAL_ORDER,
        "render": mvp["render"],
        "assets": assets,
        "scenes": scenes,
        "mission": mission,
        "audio": dict(zip(("music", "ambience"), audio_paths)),
        "busDefaultsDb": audio["busDefaultsDb"],
        "sfx": {event: {key: effect[key] for key in ("path", "bus")} for event, effect in sfx.items()},
        "actions": {
            "stamina": mvp["combatTimingSuggestions"]["actionRules"]["stamina"],
            "dodge": mvp["combatTimingSuggestions"]["actionRules"]["dodge"],
            "explorationDodgeCooldownSeconds": 0.82,
            "contactFrames": mvp["combatTimingSuggestions"]["attackContactFrame"],
            "smithPrimary": smith["primaryAttack"],
            "heavy": mvp["combatTimingSuggestions"]["actionRules"]["heavy"],
            "guard": mvp["combatTimingSuggestions"]["actionRules"]["guard"],
            "parry": mvp["combatTimingSuggestions"]["actionRules"]["parry"],
        },
        "combat": {"smith": stats, "rat": rat},
        "progression": {"levels": levels["tables"], "ratXp": rat_xp},
    }
    (output / "scenes.json").write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def stage_font(font_path):
    # Xuất glyph bitmap từ font hệ thống được chỉ định, dùng chung cho GWT và LWJGL3.
    font = ImageFont.truetype(font_path, 16)
    marks = ("", "\u0300", "\u0301", "\u0303", "\u0309", "\u0323")
    letters = "aăâeêioôơuưyAĂÂEÊIOÔƠUƯY"
    characters = {chr(code) for code in range(32, 127)} | set("đĐ—–•")
    characters.update(unicodedata.normalize("NFC", letter + mark) for letter in letters for mark in marks)
    characters = sorted(characters)
    image = Image.new("RGBA", (512, 512))
    draw = ImageDraw.Draw(image)
    ascent, descent = font.getmetrics()
    fields = [
        'info face="IRONBOUND" size=16 bold=0 italic=0 charset="" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=1,1',
        f"common lineHeight={ascent + descent} base={ascent} scaleW=512 scaleH=512 pages=1 packed=0",
        'page id=0 file="vietnamese.png"',
        f"chars count={len(characters)}",
    ]
    for index, char in enumerate(characters):
        x, y = (index % 16) * 32 + 1, (index // 16) * 32 + 1
        left, top, right, bottom = font.getbbox(char, anchor="ls")
        draw.text((x - left, y - top), char, font=font, fill="white", anchor="ls")
        advance = round(font.getlength(char))
        fields.append(f"char id={ord(char)} x={x} y={y} width={right-left} height={bottom-top} "
                      f"xoffset={left} yoffset={ascent+top} xadvance={advance} page=0 chnl=15")
    output = RUNTIME / "exploration"
    image.save(output / "vietnamese.png")
    (output / "vietnamese.fnt").write_text("\n".join(fields) + "\n", encoding="ascii")


if __name__ == "__main__":
    if not audit():
        raise SystemExit(1)
    if len(sys.argv) == 2:
        stage_scene()
        if sys.argv[1] != "--scene":
            stage_font(sys.argv[1])
