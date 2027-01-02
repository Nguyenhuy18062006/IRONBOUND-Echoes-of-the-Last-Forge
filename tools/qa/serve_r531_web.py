"""Phục vụ Web standalone và trang Developer Mode từ cùng một lần build."""

import argparse
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlsplit


class ReviewHandler(SimpleHTTPRequestHandler):
    def do_GET(self):
        if urlsplit(self.path).path != '/dev.html':
            return super().do_GET()
        html = (Path(self.directory) / 'index.html').read_bytes()
        entry = b'<div id="ironbound-game"'
        if html.count(entry) != 1:
            self.send_error(500, 'Khong tim thay diem khoi dong game')
            return
        page = html.replace(entry, entry + b' data-developer-mode="true"', 1)
        self.send_response(200)
        self.send_header('Content-Type', 'text/html; charset=utf-8')
        self.send_header('Content-Length', str(len(page)))
        self.end_headers()
        self.wfile.write(page)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('port', type=int, nargs='?', default=19490)
    parser.add_argument('--directory', type=Path, default=Path(__file__).resolve().parents[2] / 'frontend/html/build/standalone')
    args = parser.parse_args()
    if not (args.directory / 'index.html').is_file():
        parser.error('Chạy :html:standalone để tạo index.html.')
    handler = partial(ReviewHandler, directory=str(args.directory))
    with ThreadingHTTPServer(('127.0.0.1', args.port), handler) as server:
        server.serve_forever()


if __name__ == '__main__':
    main()
