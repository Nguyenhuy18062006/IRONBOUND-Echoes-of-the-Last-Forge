"""Đóng ZIP riêng cho lần xác minh Dash B, từ replay và số đo cùng lượt chạy."""

import argparse
import csv
import hashlib
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZipFile, ZIP_DEFLATED, ZIP_STORED

import cv2
from PIL import Image, ImageDraw

from package_review import clip_timestamp, ffmpeg_path, read


HEROES = ('smith', 'runebound', 'rogue', 'gadgeteer')
WEAPONS = ('native', 'bow', 'magic')
MILESTONES = {0, 3, 6, 9, 12, 15, 18, 21, 24}


def parse_case_logs(path):
    lines = read(path).splitlines()
    cases, samples, frames, transfers = {}, {}, [], []
    for line in lines:
        if line.startswith('DASH_CASE '):
            _, case, variant, surface, direction, vfx, binding = line.split()
            cases[int(case)] = (variant, surface, direction, vfx, binding)
        elif line.startswith('DASH_TICK '):
            _, case, tick, *values = line.split()
            samples.setdefault(int(case), {})[int(tick)] = values
        elif line.startswith('DASH_FRAME '):
            _, raw_frame, relative, x, y, atlas_frame = line.split()
            frames.append((int(raw_frame), int(relative), float(x), float(y), int(atlas_frame)))
        elif line.startswith('DASH_TRANSFER '):
            transfers.append(line.split()[1:])
    assert any(line.startswith('PASS dash ') for line in lines), path
    assert len(cases) == 16 and len({case[:4] for case in cases.values()}) == 16, path
    assert len(transfers) == 4 and all(row[0] == row[1] for row in transfers), path
    assert all(set(samples[case]) == set(range(25)) for case in cases), path
    return cases, samples, frames, transfers, lines


def export_video(source, target, rate):
    filter_args = [] if rate == 1 else ['-vf', 'setpts=4*PTS', '-r', '15']
    subprocess.run([ffmpeg_path(), '-hide_banner', '-loglevel', 'error', '-nostdin', '-i', str(source),
                    '-map', '0:v:0', *filter_args, '-an', '-c:v', 'libx264', '-threads', '2', '-preset',
                    'veryfast', '-crf', '23', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', str(target)], check=True)


def pose_strip(source, target, cases, frames):
    sheet = Image.new('RGB', (1440, 594), '#18191e')
    draw = ImageDraw.Draw(sheet)
    capture = cv2.VideoCapture(str(source))
    for row, direction in enumerate(('right', 'left')):
        case = next(index for index, entry in cases.items() if entry[:4] == ('B', 'ground', direction, 'off'))
        chapter = frames[case * 52:(case + 1) * 52]
        for column, atlas_frame in enumerate((3, 4, 5)):
            raw_frame = next(frame[0] for frame in chapter if frame[1] >= 0 and frame[4] == atlas_frame)
            capture.set(cv2.CAP_PROP_POS_FRAMES, raw_frame)
            ok, pixels = capture.read()
            assert ok, (source, raw_frame)
            pic = Image.fromarray(cv2.cvtColor(pixels, cv2.COLOR_BGR2RGB)).resize((480, 270), Image.Resampling.NEAREST)
            x, y = column * 480, row * 297
            sheet.paste(pic, (x, y + 27))
            draw.text((x + 9, y + 6), f'{direction} / F{atlas_frame + 1} / video frame {raw_frame}', fill='#e8d6af')
    capture.release()
    sheet.save(target)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--raw', type=Path, default=Path('build/qa/r531'))
    parser.add_argument('--output', type=Path, default=Path('build/handoff/IRONBOUND_R531_DASH_B_REVIEW.zip'))
    parser.add_argument('--web', type=Path)
    args = parser.parse_args()
    assert not args.output.exists(), f'ZIP đã tồn tại: {args.output}'
    args.output.parent.mkdir(parents=True, exist_ok=True)
    partial = args.output.with_suffix('.zip.partial')
    revision = subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip()
    with tempfile.TemporaryDirectory(dir=args.output.parent, prefix='dash-review-') as temp:
        stage = Path(temp)
        for folder in ('logs', 'video', 'poses', 'web'):
            (stage / folder).mkdir()
        with (stage/'DASH_METRICS.csv').open('w', encoding='utf-8-sig', newline='') as metrics, \
                (stage/'DASH_MILESTONES.csv').open('w', encoding='utf-8-sig', newline='') as milestones, \
                (stage/'DASH_VIDEO_INDEX.csv').open('w', encoding='utf-8-sig', newline='') as index:
            all_ticks, key_ticks, video_index = map(csv.writer, (metrics, milestones, index))
            header = 'class weapon case variant surface direction vfx binding tick time_ms x y velocity_x grounded invulnerable stamina result atlas_frame particles clip requested configured active displacement_abs'.split()
            all_ticks.writerow(header); key_ticks.writerow(header)
            video_index.writerow('video case variant surface direction vfx rawFrame trimStartFrame clipFrame clipTimeMs playbackRate tick_sample'.split())
            for hero, name in enumerate(HEROES):
                for weapon, family in enumerate(WEAPONS):
                    source = args.raw / f'dash-b-check-{hero}-{weapon}'
                    cases, samples, frames, transfers, lines = parse_case_logs(source / 'input.log')
                    trace = [line for line in lines if line.startswith(('DASH_', 'PASS dash'))]
                    (stage/'logs'/f'{name}-{family}.log').write_text('\n'.join(trace)+'\n', encoding='utf8')
                    for case, data in sorted(cases.items()):
                        origin = float(samples[case][0][0])
                        for tick, sample in sorted(samples[case].items()):
                            row = [name, family, case, *data, tick, f'{tick*1000/120:.3f}', *sample, f'{abs(float(sample[0])-origin):.6f}']
                            all_ticks.writerow(row)
                            if tick in MILESTONES:
                                key_ticks.writerow(row)
                    if weapon:
                        continue
                    assert len(frames) == 16 * 52
                    source_video = source / 'playback.mp4'
                    pose_strip(source_video, stage/'poses'/f'{name}-ground-b-off.png', cases, frames)
                    for rate, label in ((1, '1x'), (0.25, '025x')):
                        video = f'{name}-{label}.mp4'
                        export_video(source_video, stage/'video'/video, rate)
                        capture = cv2.VideoCapture(str(stage/'video'/video))
                        assert int(capture.get(cv2.CAP_PROP_FRAME_COUNT)) == len(frames)
                        assert abs(capture.get(cv2.CAP_PROP_FPS) - 60*rate) < .01
                        capture.release()
                        for case, data in sorted(cases.items()):
                            for tick in sorted(MILESTONES & {0, 6, 12, 18, 24}):
                                raw_frame = case * 52 + (12 if tick == 0 else 13 + (tick-1)//2)
                                captured = frames[raw_frame]
                                assert captured[0] == raw_frame
                                assert abs(float(samples[case][tick][0])-captured[2]) < .02
                                assert abs(float(samples[case][tick][1])-captured[3]) < .02
                                clip_frame, ms = clip_timestamp(raw_frame, 0, len(frames), 60, rate)
                                video_index.writerow([video,case,*data[:4],raw_frame,0,clip_frame,f'{ms:.3f}',rate,tick])
        if args.web:
            for name in ('dash-default-help.png', 'dash-alternate-after-reset-help.png'):
                (stage/'web'/name).write_bytes((args.web/name).read_bytes())
        (stage/'README.md').write_text(f'''# IRONBOUND R5.3.1 · Xác minh Dash B

Mốc Git khi đóng gói `{revision}`. Dash B mặc định trong core. Ma trận Native có 32 lượt B, 32 lượt A. Bow và Magic bổ sung mỗi họ 32 lượt B và 32 lượt A. Replay trong Trại ở 120 tick/s, video lấy frame thật ở 60 Hz; bản 0,25× phát 15 khung/s, cùng nội dung và thứ tự. Không có âm thanh.

Xem `video/` theo lớp. `DASH_VIDEO_INDEX.csv` đối chiếu frame với từng mốc tick, `DASH_MILESTONES.csv` ghi dịch chuyển, profile yêu cầu, cấu hình và profile thực. `poses/` có F4, F5, F6 của B trên đất khi tắt VFX ở hai hướng. `logs/` giữ bằng chứng chuyển phòng hai chiều. Các ảnh Web nếu có chụp HUD mới mở và A sau F7.

Kết luận **NO-GO cho 19 cảnh**. Hồ sơ này xác minh Dash, chưa nghiệm thu toàn bộ combat, boss, save hoặc animation đứng đang chờ ZIP.
''', encoding='utf8')
        videos = sorted((stage/'video').glob('*.mp4'))
        with ZipFile(partial, 'w') as zipped:
            for path in sorted(stage.rglob('*')):
                if path.is_file():
                    zipped.write(path, path.relative_to(stage).as_posix(), ZIP_STORED if path.suffix in ('.mp4','.png') else ZIP_DEFLATED)
        extracted = stage/'verify'
        with ZipFile(partial) as zipped:
            assert zipped.testzip() is None
            zipped.extractall(extracted)
        for source in videos:
            path = extracted/'video'/source.name
            subprocess.run([ffmpeg_path(), '-loglevel', 'error', '-xerror', '-nostdin', '-threads', '2', '-i', str(path), '-map', '0:v:0', '-f', 'null', '-'], check=True)
        partial.replace(args.output)
    with args.output.open('rb') as archive:
        print(f'{args.output}: {args.output.stat().st_size} bytes; SHA-256 {hashlib.file_digest(archive,"sha256").hexdigest()}')


if __name__ == '__main__':
    main()
