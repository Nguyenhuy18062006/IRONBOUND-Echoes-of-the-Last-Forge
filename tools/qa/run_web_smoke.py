from contextlib import ExitStack
from pathlib import Path
import argparse
import shutil, socket, subprocess, sys, tempfile, time, urllib.request

root=Path.cwd()
parser = argparse.ArgumentParser(description='Chạy bài kiểm tra WebGL trên Chrome.')
parser.add_argument('--web', type=Path, default=root/'frontend/html/build/standalone')
parser.add_argument('--output', type=Path, default=root/'build/qa/web-smoke')
parser.add_argument('--chrome', type=Path, default=Path('C:/Program Files/Google/Chrome/Application/chrome.exe'))
parser.add_argument('--width', type=int, choices=(960, 1280, 1920), default=960)
mode = parser.add_mutually_exclusive_group()
mode.add_argument('--gates', action='store_true')
mode.add_argument('--save', action='store_true')
mode.add_argument('--air-magic', action='store_true')
mode.add_argument('--air-bow', action='store_true')
mode.add_argument('--forge', action='store_true')
mode.add_argument('--forge-save', type=Path, help='Bản lưu fixture từ ReviewControls532 forge-late')
mode.add_argument('--chapter-one-save', type=Path, help='Bản lưu fixture từ ReviewChapterOne')
mode.add_argument('--chapter-two-save', type=Path, help='Bản lưu đã đạt cấp mở Chương II')
mode.add_argument('--chapter-three-save', type=Path, help='Bản lưu đã đạt cấp mở Chương III')
mode.add_argument('--chapter-four-save', type=Path, help='Bản lưu đã đạt cấp mở Chương IV')
mode.add_argument('--ending-save', type=Path, help='Bản lưu đã hạ Người Gác và chưa chọn kết thúc')
mode.add_argument('--companions-save', type=Path, help='Bản lưu đã đủ điều kiện trả nhiệm vụ cá nhân ở Trại')
mode.add_argument('--production', action='store_true', help='Chơi mới và Tiếp tục qua trang index.html')
mode.add_argument('--production-legacy', type=Path, help='Chuyển bản lưu R5 qua Tiếp tục ở trang index.html')
args = parser.parse_args()
web, output, chrome = args.web.resolve(), args.output.resolve(), args.chrome.resolve()
output.mkdir(parents=True, exist_ok=True)
node=shutil.which('node')
assert chrome.is_file() and node

def port():
    with socket.socket() as server:
        server.bind(('127.0.0.1',0))
        return server.getsockname()[1]

http,debug=port(),port()
url=f'http://127.0.0.1:{http}/' + ('index.html' if args.production or args.production_legacy else 'dev.html')
with ExitStack() as stack:
    profile = Path(tempfile.mkdtemp(prefix='chrome-', dir=output))

    def remove_profile():
        for attempt in range(20):
            try:
                shutil.rmtree(profile)
                return
            except FileNotFoundError:
                return
            except OSError:
                if attempt == 19:
                    raise
                time.sleep(.25)

    stack.callback(remove_profile)

    def start(args,log_path, browser_tree=False):
        log=stack.enter_context((output/log_path).open('wb'))
        process=subprocess.Popen(args,stdout=log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW)
        def close():
            if process.poll() is None:
                if browser_tree:
                    subprocess.run(['taskkill', '/PID', str(process.pid), '/T', '/F'],
                                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=False)
                else:
                    process.terminate()
                try: process.wait(timeout=8)
                except subprocess.TimeoutExpired: process.kill(); process.wait()
        stack.callback(close)
        return process
    server=start([sys.executable,'tools/qa/serve_r531_web.py',str(http),'--directory',str(web)],'http.log')
    browser=start([str(chrome),'--headless=new','--mute-audio','--no-sandbox','--no-first-run','--no-default-browser-check','--disable-background-networking',
                   f'--user-data-dir={profile}',f'--remote-debugging-port={debug}','--window-size=960,540',
                   '--force-device-scale-factor=1','--disable-crash-reporter','--disable-breakpad',
                   '--disable-gpu-sandbox','--use-angle=swiftshader','--enable-unsafe-swiftshader','about:blank'],
                   'chrome.log', browser_tree=True)
    for i in range(50):
        if server.poll() is not None or browser.poll() is not None:
            raise RuntimeError('Không mở được Chrome hoặc máy chủ kiểm thử; xem log')
        try:
            with urllib.request.urlopen(f'http://127.0.0.1:{debug}/json/version',timeout=1): pass
            with urllib.request.urlopen(url,timeout=1): pass
            break
        except OSError:
            time.sleep(.2)
    else: raise RuntimeError('Chrome CDP chưa sẵn sàng')
    test = ('forge' if args.forge or args.forge_save else 'gates' if args.gates else 'forest' if args.chapter_two_save
            else 'mine' if args.chapter_three_save else 'city' if args.chapter_four_save else 'ending' if args.ending_save
            else 'companions' if args.companions_save else 'production' if args.production or args.production_legacy
            else 'save' if args.save or args.chapter_one_save else 'air-magic' if args.air_magic
            else 'air-bow' if args.air_bow else 'r532')
    command = [node,'tools/qa/check_r531_web.cjs',str(output),url,str(debug),test,str(args.width)]
    fixture = (args.chapter_one_save or args.chapter_two_save or args.chapter_three_save or args.chapter_four_save
               or args.ending_save or args.companions_save or args.forge_save or args.production_legacy)
    if fixture:
        command.append(str(fixture.resolve(strict=True)))
    result=subprocess.run(command,
                          cwd=root,capture_output=True,text=True,encoding='utf8',timeout=90)
    (output/'result.log').write_text(result.stdout+result.stderr,encoding='utf8')
    print(result.stdout+result.stderr,flush=True)
    result.check_returncode()
