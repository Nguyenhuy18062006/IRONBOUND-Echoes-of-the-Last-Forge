"""Chạy các replay và phép đo LWJGL3 của IRONBOUND R5.3.1."""

import argparse
import os
from pathlib import Path
import subprocess
import sys


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
LIBS = ROOT / 'frontend/lwjgl3/build/install/lwjgl3/lib'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('test', choices=('capture', 'charge', 'scene', 'boss', 'bench', 'idle532', 'controls532', 'gates532', 'save532'))
    parser.add_argument('case', help='Tên thư mục đầu ra cho lượt chạy')
    parser.add_argument('--hero', type=int, choices=range(4), default=0)
    parser.add_argument('--weapon', type=int, choices=range(3), default=0)
    parser.add_argument('--mode', default='--r53-review')
    parser.add_argument('--width', type=int, choices=(960, 1280, 1920), default=960)
    parser.add_argument('--shader', choices=('OFF', 'LITE', 'LIT'), default='LITE')
    parser.add_argument('--trace-only', action='store_true', help='Chỉ lưu log playback capture')
    args = parser.parse_args()
    if not args.case or not all(ch.isascii() and (ch.isalnum() or ch in '-_') for ch in args.case):
        parser.error('Tên lượt chạy chỉ dùng chữ, số, dấu gạch nối và dấu gạch dưới.')
    if not (LIBS / 'core.jar').is_file():
        parser.error('Chạy :lwjgl3:installDist để tạo classpath Desktop.')
    if args.trace_only and args.test != 'capture':
        parser.error('Dùng --trace-only với capture.')

    work = ROOT / 'build/qa/r531'
    output = work / args.case
    if output.exists():
        parser.error(f'Đã có bằng chứng tại {output.relative_to(ROOT)}. Chọn tên lượt mới.')
    classes = work / 'classes'
    native = work / 'native'
    for directory in (classes, native, output):
        directory.mkdir(parents=True, exist_ok=True)
    sources = ['R531ReviewCapture', 'ReviewBench', 'ReviewCharge', 'ReviewScenes', 'ReviewIdle532', 'ReviewControls532']
    dependencies = str(LIBS / '*')
    subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', dependencies, '-d', str(classes),
                    *(str(HERE / (name + '.java')) for name in sources)], cwd=ROOT, check=True)

    location = output.relative_to(ROOT).as_posix()
    hero, weapon = str(args.hero), str(args.weapon)
    entry_points = {
        'capture': ['R531ReviewCapture', hero, weapon, location, str(args.width), args.mode, str(args.trace_only).lower()],
        'charge': ['ReviewCharge', hero, weapon, location],
        'scene': ['ReviewScenes', hero, location],
        'boss': ['ReviewScenes', hero, location, 'boss'],
        'bench': ['ReviewBench', args.shader, str(args.width)],
        'idle532': ['ReviewIdle532', hero, weapon, location],
        'controls532': ['ReviewControls532', location, str(args.width)],
        'gates532': ['ReviewControls532', location, str(args.width), 'gates'],
        'save532': ['ReviewControls532', location, str(args.width), 'save'],
    }
    command = ['java', '--enable-native-access=ALL-UNNAMED', '-Dfile.encoding=UTF-8',
               f'-Djava.io.tmpdir={native}', f'-Dorg.lwjgl.system.SharedLibraryExtractPath={native}',
               f'-Dironbound.qa.work={work.relative_to(ROOT).as_posix()}',
               f'-Dironbound.qa.python={sys.executable}', '-cp', os.pathsep.join((str(classes), dependencies)),
               *entry_points[args.test]]
    with (output / 'input.log').open('wb') as log:
        subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, check=True)
    print(location)


if __name__ == '__main__':
    main()
