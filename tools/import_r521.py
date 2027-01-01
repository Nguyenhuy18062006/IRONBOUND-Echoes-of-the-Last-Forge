"""Xuất atlas đã đóng gói và dữ liệu runtime R5.2.1 từ bộ nguồn đã xác minh."""

import hashlib
import json
from pathlib import Path
import shutil


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "frontend/art-source/release-r521/IRONBOUND_R5_2_1_HANDOFF"
TARGET = ROOT / "frontend/assets/r521"


def read(name):
    return json.loads((SOURCE / "runtime" / name).read_text(encoding="utf-8"))


def write(name, data):
    (TARGET / name).write_text(
        json.dumps(data, ensure_ascii=False, separators=(",", ":")) + "\n",
        encoding="utf-8",
    )


def import_pack():
    packed = read("R521_PACKED_ASSET_MANIFEST.json")
    bindings = read("R521_ACTION_BINDINGS.json")
    layouts = read("R52_LEVEL_LAYOUTS.json")
    camp = layouts["scenes"]["camp"]
    camp["platforms"].append({
        "id": "forge_ledge", "rect": [865, 512, 225, 28], "surfaceY": 512,
        "collision": "oneWay", "material": "metal",
    })
    for scene in (camp, layouts["scenes"]["dungeon_entry"]):
        scene["previewPlayable"] = True
    assets = {}
    pages = {}
    for asset_id, asset in packed["assets"].items():
        if asset["kind"] == "background":
            pages[asset["path"]] = asset["sha256"]
            assets[asset_id] = {"kind": "background", "path": asset["path"]}
            continue
        pages.update((texture["path"], texture["sha256"]) for texture in asset["textures"])
        frames = asset["frames"]
        if any(index != frame["index"] for index, frame in enumerate(frames)):
            raise ValueError(f"Thứ tự frame sai trong {asset_id}")
        assets[asset_id] = {
            "kind": asset["kind"],
            "textures": [texture["path"] for texture in asset["textures"]],
            "facing": asset["nativeFacing"],
            "standingHeight": asset["standingReferenceHeightPx"],
            "frames": [
                [frame["texture"], *frame["rectPx"], *frame["pivotPx"], *frame["alphaCoreBoundsPx"]]
                for frame in frames
            ],
            "clips": {clip["id"]: clip for clip in asset.get("clips", [])},
            "cells": {cell["id"]: cell["frameIndex"] for cell in asset.get("cells", [])},
        }
        sockets = {str(frame["index"]): frame["socketsPx"] for frame in frames if frame.get("socketsPx")}
        if sockets:
            assets[asset_id]["frameSockets"] = sockets
    for path, digest in pages.items():
        if hashlib.sha256((SOURCE / path).read_bytes()).hexdigest() != digest:
            raise ValueError(f"SHA-256 của texture sai: {path}")
    for path in pages:
        destination = TARGET / path
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(SOURCE / path, destination)
    write("art.json", {"heroHeight": packed["logicalHeroHeight"], "assets": assets, "bindings": bindings})
    write("layouts.json", layouts)
    print(f"Đã nhập {len(assets)} asset, {len(pages)} texture, {len(layouts['scenes'])} layout.")


if __name__ == "__main__":
    import_pack()
