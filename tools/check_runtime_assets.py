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
    catalog = set(RUNTIME['files'])
    for directory in RUNTIME['trees']:
        catalog.update(p.relative_to(root).as_posix() for p in (root / directory).rglob('*') if p.is_file())
    for manifest in sorted(path for path in catalog if path.startswith('data/') and path.endswith('.json')):
        missing = set(runtime_references(json.loads((root / manifest).read_bytes()))) - catalog
        assert not missing, f'{manifest}: tham chiếu ngoài danh mục {sorted(missing)}'
    return catalog


def runtime_references(value):
    if isinstance(value, dict):
        for child in value.values():
            yield from runtime_references(child)
    elif isinstance(value, list):
        for child in value:
            yield from runtime_references(child)
    elif isinstance(value, str) and value.partition('/')[0] in RUNTIME_ROOTS and value.endswith(('.png', '.wav', '.ogg', '.json')):
        yield value


def validate_jar(path, required, source):
    with ZipFile(path) as archive:
        entries = {item.filename for item in archive.infolist() if not item.is_dir()}
        assert not (required - entries), f'{path}: thiếu {sorted(required - entries)}'
        for asset in sorted(required):
            assert archive.read(asset) == (source / asset).read_bytes(), f'{path}: payload sai tại {asset}'
    assets = {name for name in entries if name.partition('/')[0] in
              {'characters', 'enemies', 'effects', 'assets', 'maps', 'props', 'items'} | RUNTIME_ROOTS}
    assert all(allowed(name) for name in assets), f'{path}: sinh thêm {sorted(p for p in assets if not allowed(p))}'
    print(f'{path}: PASS {len(assets)} runtime files, {path.stat().st_size:,} byte')


def validate_web(root, required, source):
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
    for asset in sorted(required):
        assert (root / entries[asset]).read_bytes() == (source / asset).read_bytes(), f'Web: payload sai tại {asset}'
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
        validate_jar(path, required, args.assets)
    validate_web(args.web, required, args.assets)


if __name__ == '__main__':
    main()
