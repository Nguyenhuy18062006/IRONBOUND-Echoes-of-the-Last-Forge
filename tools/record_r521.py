"""Ghi frame RGBA từ phiên replay Desktop LWJGL3 thành MP4 60 FPS."""

import sys

import cv2
import numpy as np


def main():
    width, height = map(int, sys.argv[1:3])
    path = sys.argv[3]
    fps = int(sys.argv[4]) if len(sys.argv) > 4 else 60
    writer = cv2.VideoWriter(path, cv2.VideoWriter_fourcc(*"mp4v"), fps, (width, height))
    if not writer.isOpened():
        raise OSError(f"Không mở được bộ ghi video {path}")
    stride = width * height * 4
    try:
        while data := sys.stdin.buffer.read(stride):
            if len(data) != stride:
                raise ValueError("Frame RGBA chưa đủ byte")
            rgba = np.frombuffer(data, dtype=np.uint8).reshape((height, width, 4))
            writer.write(cv2.cvtColor(cv2.flip(rgba, 0), cv2.COLOR_RGBA2BGR))
    finally:
        writer.release()


if __name__ == "__main__":
    main()
