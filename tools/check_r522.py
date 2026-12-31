"""Kiểm tra atlas RC1 và các tham chiếu chéo từ thư mục runtime hoặc ZIP bàn giao."""

import argparse
from collections import Counter
import hashlib
import io
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "frontend/assets"


def check(ok, label):
    if not ok:
        raise ValueError(label)


def validate(files):
    read = lambda name: json.loads(files[name])
    old = json.loads((ASSETS / "r521/art.json").read_bytes())["assets"]
    new = read("r522/art.json")["assets"]
    check(not old.keys() & new.keys(), "Trùng ID R5.2.1")
    all_assets = {**old, **new}
    pages = {path: Image.open(io.BytesIO(data)) for path, data in files.items() if path.endswith(".png")}
    counts = Counter()
    clip_count = 0
    for key, asset in new.items():
        check(asset["facing"] in ("left", "right") and asset["standingHeight"] > 0, key)
        for page, x, y, w, h, px, py, left, top, right, bottom in asset["frames"]:
            check(0 <= page < len(asset["textures"]), key)
            image = pages[asset["textures"][page]]
            check(image.mode == "RGBA" and 0 <= x < x+w <= image.width and 0 <= y < y+h <= image.height, key)
            check(0 <= left < right <= w and 0 <= top < bottom <= h, key)
            check(asset["kind"] == "vfx" or 0 <= px <= w and 0 <= py <= h, key)
            check(image.crop((x,y,x+w,y+h)).getchannel("A").getbbox(), key + " alpha")
            counts[asset["kind"]] += 1
        for name, clip in asset["clips"].items():
            indices = clip["frameIndices"]
            check(indices and all(0 <= i < len(asset["frames"]) for i in indices), key + "/" + name)
            times = clip.get("frameDurationsMs", [clip["suggestedFrameMs"]] * len(indices))
            check(len(times) == len(indices) and min(times) > 0 and type(clip["loop"]) is bool, name)
            clip_count += 1
    check(set(pages) == {p for a in new.values() for p in a["textures"]}, "Danh sách trang atlas")

    def bound_clip(binding):
        return all_assets[binding["asset"]]["clips"][binding["clip"]]

    for group in read("r522/bindings.json").values():
        for binding in group.values():
            clip = bound_clip(binding)
            check(all(0 <= i < len(clip["frameIndices"]) for i in binding.get("sequence", [])), binding)
    attacks = read("r522/attacks.json")
    enemies = json.loads((ASSETS / "r5/assets.json").read_bytes())["campaign"]["enemies"]
    check(set(attacks) == {a["id"] for e in enemies.values() for a in e["attacks"]}, "Danh sách attack ID")
    for enemy in enemies.values():
        for attack in enemy["attacks"]:
            mapping = attacks[attack["id"]]
            check(mapping["asset"] == "r521." + enemy["enemyAssetId"], attack["id"])
            check(all(mapping[k] == attack[k] for k in ("telegraphMs", "recoveryMs")), attack["id"])
            check(0 <= mapping["activeFrameCandidate"] < len(bound_clip(mapping)["frameIndices"]), attack["id"])
            bound_clip(mapping["effect"])
    for key, points in read("r522/socket-candidates.json").items():
        frames = all_assets[key]["frames"]
        check(len(points) == len(frames), key)
        for frame, sockets in zip(frames, points):
            for name, (x, y) in sockets.items():
                check(0 <= x <= frame[3] and 0 <= y <= frame[4], key + "/" + name)
    print(f"{len(pages)} PNG, {len(new)} asset, {clip_count} clip, {dict(counts)}, {len(attacks)} attack ID")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--zip", type=Path)
    parser.add_argument("--import-assets", action="store_true")
    args = parser.parse_args()
    if args.zip:
        with ZipFile(args.zip) as archive:
            members = [i.filename for i in archive.infolist() if not i.is_dir()]
            check(len(set(members)) == len(members), "Trùng tên tệp ZIP")
            listed = {}
            for line in archive.read("SHA256SUMS.txt").decode().splitlines():
                digest, name = line.split("  ./", 1)
                listed[name] = digest
            check(set(listed) == set(members) - {"SHA256SUMS.txt"}, "Danh sách checksum")
            files = {}
            for name, expected in listed.items():
                data = archive.read(name)
                check(hashlib.sha256(data).hexdigest() == expected, name)
                if name.startswith("r522/"):
                    check(name == "r522/" + Path(name).name and "\\" not in name and ":" not in name, name)
                    files[name] = data
        validate(files)
        if args.import_assets:
            (ASSETS / "r522").mkdir(exist_ok=True)
            for name, data in files.items():
                path = ASSETS / name
                check(not path.exists() or path.read_bytes() == data, f"Tệp đã thay đổi: {name}")
            for name, data in files.items():
                if not (ASSETS / name).exists():
                    (ASSETS / name).write_bytes(data)
    else:
        check(not args.import_assets, "Cần chỉ định --zip khi nhập")
        validate({p.relative_to(ASSETS).as_posix(): p.read_bytes() for p in (ASSETS / "r522").iterdir() if p.is_file()})


if __name__ == "__main__":
    main()
