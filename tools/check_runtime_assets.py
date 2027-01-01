"""Xác minh asset trong bản Desktop và Web standalone sau khi đóng gói."""

import argparse
import json
from pathlib import Path
from zipfile import ZipFile


RUNTIME = json.loads((Path(__file__).resolve().parents[1] / 'gradle/runtime-assets.json').read_bytes())
RUNTIME_ROOTS = {p.split('/', 1)[0] for p in RUNTIME['trees'] + RUNTIME['files']}


def allowed(path):
    return (path in RUNTIME['files'] or path == 'assets'
            or any(path == tree or path.startswith(tree + '/') for tree in RUNTIME['trees'])
            or any(p.startswith(path + '/') for p in RUNTIME['trees'] + RUNTIME['files']))


def required_assets(root):
    new = root / 'r53'
    load = lambda name: json.loads((new / name).read_bytes())
    textures = {page for asset in load('art.json')['assets'].values() for page in asset['textures']}
    materials = set(load('materials.json').values())
    air = {layer['overlay'] for layer in load('air/layers.json').values()}
    shaders = {f'r53/shaders/{name}' for name in ('sprite.vert', 'lite.frag', 'lit.frag')}
    manifests = {p.relative_to(root).as_posix() for p in new.rglob('*.json')}
    audio = json.loads((root / 'r5/assets.json').read_bytes())['audio']['tracks']
    catalog = set(RUNTIME['files']) | {'exploration/licenses/NotoSans-OFL.txt'}
    for directory in RUNTIME['trees']:
        catalog.update(p.relative_to(root).as_posix() for p in (root / directory).rglob('*') if p.is_file())
    return textures | materials | air | shaders | manifests | catalog | {track['path'] for track in audio.values()}


def validate_jar(path, required):
    with ZipFile(path) as archive:
        entries = {item.filename for item in archive.infolist() if not item.is_dir()}
    assets = {name for name in entries if name.partition('/')[0] in
              {'characters', 'enemies', 'effects', 'assets', 'maps', 'props', 'items'} | RUNTIME_ROOTS}
    assert not (required - entries), f'{path}: thiếu {sorted(required - entries)}'
    assert all(allowed(name) for name in assets), f'{path}: sinh thêm {sorted(p for p in assets if not allowed(p))}'
    print(f'{path}: PASS {len(assets)} runtime files, {path.stat().st_size:,} byte')


def validate_web(root, required):
    entries = {}
    manifest = (root / 'assets.txt').read_bytes()
    assert b'\r' not in manifest, 'GWT preloader yêu cầu manifest phân cách bằng LF'
    for line in manifest.decode('utf-8').splitlines():
        kind, name, encoded, *_ = line.split(':')
        assert allowed(name), f'Web standalone còn tài nguyên ngoài phạm vi: {name}'
        if kind != 'd':
            assert (root / encoded).is_file(), f'Web alias thiếu: {encoded}'
            entries[name] = encoded
    assert not (required - entries.keys()), f'Web standalone thiếu {sorted(required - entries.keys())}'
    file_paths = {p.relative_to(root).as_posix() for p in root.rglob('*') if p.is_file()}
    assert file_paths == set(entries.values()) | {'assets.txt'}, 'Web có payload ngoài manifest'
    print(f'{root}: PASS {len(entries)} runtime files, {sum((root / entry).stat().st_size for entry in file_paths):,} byte')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--assets', type=Path, default=Path('frontend/assets'))
    parser.add_argument('--jar', action='append', type=Path, required=True)
    parser.add_argument('--web', type=Path, required=True)
    args = parser.parse_args()
    required = required_assets(args.assets)
    for path in args.jar:
        validate_jar(path, required)
    validate_web(args.web, required)


if __name__ == '__main__':
    main()
