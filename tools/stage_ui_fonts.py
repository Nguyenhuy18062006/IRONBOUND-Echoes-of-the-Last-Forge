"""Tạo hai atlas chữ IRONBOUND ở mật độ 2× cho Desktop và WebGL."""

import argparse
from pathlib import Path

from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "frontend/assets/fonts"
PUNCTUATION = "•…‘’“”–—−←→↑↓"
VIETNAMESE = "ĂăÂâÊêĨĩÔôƠơŨũƯưĐđ" + "".join(map(chr, range(0x1EA0, 0x1EFA)))


def stage(source, name, size, weight):
    with TTFont(source) as font_info:
        cmap = font_info.getBestCmap()
        axes = [weight if axis.axisTag == "wght" else axis.defaultValue for axis in font_info["fvar"].axes]
    missing = set(VIETNAMESE) - set(map(chr, cmap))
    if missing:
        raise ValueError(f"{source}: thiếu chữ tiếng Việt {''.join(sorted(missing))}")
    letters = set(map(chr, range(32, 127))) | set(map(chr, range(160, 256))) | set(VIETNAMESE + PUNCTUATION)
    letters = sorted(letter for letter in letters if ord(letter) in cmap)
    font = ImageFont.truetype(str(source), size)
    font.set_variation_by_axes(axes)
    ascent, descent = font.getmetrics()
    atlas_width = 512
    glyphs = []
    x = y = 2
    row_height = 0
    stroke = 2
    for letter in letters:
        left, top, right, bottom = font.getbbox(letter, stroke_width=stroke, anchor="ls")
        width, height = right - left, bottom - top
        if letter.isspace():
            width = height = 0
        if x + width + 2 > atlas_width:
            y += row_height + 4
            x, row_height = 2, 0
        advance = round(font.getlength(letter))
        glyphs.append((letter, x, y, left, top, width, height, advance))
        x += width + 4
        row_height = max(row_height, height)
    atlas_height = 1 << (y + row_height + 1).bit_length()
    image = Image.new("RGBA", (atlas_width, atlas_height))
    draw = ImageDraw.Draw(image)
    records = []
    for letter, x, y, left, top, width, height, advance in glyphs:
        if height:
            draw.text((x - left, y - top), letter, font=font, fill="white", anchor="ls",
                      stroke_width=stroke, stroke_fill=(16, 10, 8, 195))
        records.append(f"char id={ord(letter)} x={x} y={y} width={width} height={height} "
                       f"xoffset={left} yoffset={ascent + top} xadvance={advance} page=0 chnl=15")
    kerning = []
    advances = {letter: font.getlength(letter) for letter in letters}
    for first in letters:
        for second in letters:
            offset = round(font.getlength(first + second) - advances[first] - advances[second])
            if offset:
                kerning.append(f"kerning first={ord(first)} second={ord(second)} amount={offset}")
    fields = [
        f'info face="{name}" size={size} bold=0 italic=0 charset="" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=4,4',
        f"common lineHeight={ascent + descent} base={ascent} scaleW={atlas_width} scaleH={atlas_height} pages=1 packed=0",
        f'page id=0 file="{name}.png"',
        f"chars count={len(records)}",
        *records,
        f"kernings count={len(kerning)}",
        *kerning,
    ]
    OUTPUT.mkdir(parents=True, exist_ok=True)
    image.save(OUTPUT / f"{name}.png", optimize=True)
    (OUTPUT / f"{name}.fnt").write_text("\n".join(fields) + "\n", encoding="ascii", newline="\n")
    print(f"{name}: {len(records)} glyph, {len(kerning)} cặp kerning, {atlas_width} × {atlas_height}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("body", type=Path, help="Noto Sans variable TTF")
    parser.add_argument("heading", type=Path, help="Cormorant Garamond variable TTF")
    args = parser.parse_args()
    stage(args.body, "noto-sans-ui", 32, 500)
    stage(args.heading, "cormorant-ui", 38, 650)


if __name__ == "__main__":
    main()
