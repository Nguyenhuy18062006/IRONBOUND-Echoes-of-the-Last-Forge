"""Xác minh và ghép patch idle R5.3.2 vào manifest hiện hành."""

import argparse
import hashlib
from io import BytesIO
import json
from pathlib import Path, PurePosixPath
from zipfile import ZipFile

from PIL import Image


ROOT = Path(__file__).resolve().parents[1] / 'frontend/assets'
HEROES = ('smith', 'runebound', 'rogue', 'gadgeteer')
FAMILIES = ('native', 'bow', 'magic')
CLIPS = {'idle_normal': 16, 'idle_combat': 12, 'idle_exhausted': 12}


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f'Khóa JSON trùng: {key}')
        result[key] = value
    return result


def parse(data):
    return json.loads(data, object_pairs_hook=unique_object)


def append(target, items):
    for key, value in items.items():
        assert key not in target or target[key] == value, f'Xung đột khóa {key}'
        target.setdefault(key, value)


def verify(archive):
    files = [entry.filename for entry in archive.infolist() if not entry.is_dir()]
    assert len(files) == len(set(files)), 'ZIP có tên trùng'
    sums = dict(line.split('  ', 1)[::-1] for line in archive.read('SHA256SUMS.txt').decode('utf8').splitlines())
    assert set(files) == {*sums, 'SHA256SUMS.txt'}, 'Danh sách checksum không khớp ZIP'
    content = {}
    for path, checksum in sums.items():
        name = PurePosixPath(path)
        assert not name.is_absolute() and '..' not in name.parts and '\\' not in path and ':' not in path
        content[path] = archive.read(path)
        assert hashlib.sha256(content[path]).hexdigest() == checksum, path
    art = parse(content['patch/art.json'])
    bindings = parse(content['patch/bindings.json'])
    materials = parse(content['patch/materials.json'])
    assert art['schemaVersion'] == 1 and set(art) == {'schemaVersion', 'assets'}
    assert set(bindings) == {'heroBindings', 'sync'} and not bindings['sync']
    assert set(bindings['heroBindings']) == {f'{hero}/{family}' for hero in HEROES for family in FAMILIES}
    assert set(art['assets']) == set(materials) == {f'r532.hero.{hero}.{family}' for hero in HEROES for family in FAMILIES}
    assert set(path for path in content if path.startswith('payload/')) == {
        f'payload/r53/idle532/{layer}/{hero}_{family}.png' for layer in ('sprites', 'light') for hero in HEROES for family in FAMILIES}
    periods = parse(content['qa/periods.json'])
    for group, binding in bindings['heroBindings'].items():
        hero, family = group.split('/')
        aid = f'r532.hero.{hero}.{family}'
        asset = art['assets'][aid]
        assert set(binding) == set(asset['clips']) == set(CLIPS)
        assert asset['standingHeight'] == 160 and asset['facing'] == 'right'
        assert asset['textures'] == [f'r53/idle532/sprites/{hero}_{family}.png']
        assert materials[aid] == f'r53/idle532/light/{hero}_{family}.png'
        sprite, light = [Image.open(BytesIO(content[f'payload/{path}'])).convert('RGBA') for path in (asset['textures'][0], materials[aid])]
        assert sprite.size == light.size == (1280, 900)
        frames = asset['frames']
        assert len(frames) == 40
        offset = 0
        for action, count in CLIPS.items():
            clip = asset['clips'][action]
            assert binding[action] == {'asset': aid, 'clip': action}
            assert clip['loop'] and clip['frameIndices'] == list(range(offset, offset + count))
            assert len(clip['frameDurationsMs']) == count and min(clip['frameDurationsMs']) > 0
            assert periods[group][action] == {'durationMs': sum(clip['frameDurationsMs']), 'frames': count}
            feet = set()
            for i in clip['frameIndices']:
                page, x, y, width, height, px, py, left, top, right, bottom = frames[i]
                assert (page, x, y, width, height, px, py) == (0, i % 8 * 160, i // 8 * 180, 160, 180, 68, 174)
                assert 0 <= left < right <= width and 0 <= top < bottom <= py
                assert asset['frameSockets'][str(i)]['ground'] == [px, py]
                box = (x, y + py - 12, x + width, y + py)
                feet.add(sprite.crop(box).tobytes())
            assert len(feet) == 1, (aid, action, 'Chân thay đổi trong cùng clip')
            offset += count
    return content, art, bindings, materials


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('zip', type=Path)
    parser.add_argument('--apply', action='store_true')
    args = parser.parse_args()
    with ZipFile(args.zip) as archive:
        content, art, bindings, materials = verify(archive)
    updates = {}
    for name, update in [('art.json', art), ('materials.json', materials), ('bindings.json', bindings)]:
        path = ROOT / 'r53' / name
        original = path.read_bytes()
        merged = parse(original)
        if name == 'art.json':
            assert merged['schemaVersion'] == art['schemaVersion']
            append(merged['assets'], update['assets'])
        elif name == 'bindings.json':
            for group, actions in update['heroBindings'].items():
                append(merged['heroBindings'][group], actions)
        else:
            append(merged, update)
        if merged != parse(original):
            formatting = {'indent': 2} if b'\n  ' in original else {'separators': (',', ':')}
            updates[path] = (json.dumps(merged, ensure_ascii=False, **formatting) + '\n').encode('utf8')
    for name, payload in content.items():
        if name.startswith('payload/'):
            path = ROOT / name.removeprefix('payload/')
            assert path.resolve().is_relative_to(ROOT), path
            if path.exists():
                assert path.read_bytes() == payload, f'PNG đã khác: {path}'
            else:
                updates[path] = payload
    if args.apply:
        for path, data in updates.items():
            path.parent.mkdir(parents=True, exist_ok=True)
            pending = path.with_suffix(path.suffix + '.idle532-tmp')
            pending.write_bytes(data)
            pending.replace(path)
    print(f'PASS 36 clip, 480 frame, 24 trang; {len(updates)} tệp cần cập nhật')


if __name__ == '__main__':
    main()
