import ctypes as C
from ctypes import wintypes as W
from pathlib import Path
import argparse
import os, shutil, subprocess, time

root=Path.cwd()
parser = argparse.ArgumentParser(description='Kiểm tra vòng render của app-image Windows.')
parser.add_argument('--exe', type=Path, default=root/'build/windows-release/IRONBOUND-R53/IRONBOUND-R53.exe')
parser.add_argument('--output', type=Path, default=root/'build/qa/exe-smoke')
args = parser.parse_args()
work, exe = args.output.resolve(), args.exe.resolve()
work.mkdir(parents=True, exist_ok=True)
if not exe.is_file():
    parser.error(f'Không tìm thấy EXE: {exe}')
cache=work/'exe-native'
cache.mkdir(exist_ok=True)
profile=work/'exe-smoke-home'
profile.mkdir(exist_ok=True)
env=dict(os.environ,JAVA_TOOL_OPTIONS=f'-Duser.home={profile} -Djava.io.tmpdir={cache} -Dorg.lwjgl.system.SharedLibraryExtractPath={cache}')

class Process(C.Structure):
    _fields_=[('dwSize',W.DWORD),('cntUsage',W.DWORD),('pid',W.DWORD),('heap',C.c_size_t),('module',W.DWORD),('threads',W.DWORD),('parent',W.DWORD),('priority',W.LONG),('flags',W.DWORD),('name',W.WCHAR*260)]
k=C.WinDLL('kernel32',use_last_error=True)
k.CreateToolhelp32Snapshot.argtypes=[W.DWORD,W.DWORD]
k.CreateToolhelp32Snapshot.restype=W.HANDLE
k.Process32FirstW.argtypes=k.Process32NextW.argtypes=[W.HANDLE,C.POINTER(Process)]
k.OpenProcess.argtypes=[W.DWORD,W.BOOL,W.DWORD]
k.OpenProcess.restype=W.HANDLE
k.WaitForSingleObject.argtypes=[W.HANDLE,W.DWORD]
k.WaitForSingleObject.restype=W.DWORD
k.TerminateProcess.argtypes=[W.HANDLE,W.UINT]
k.TerminateProcess.restype=W.BOOL
k.CloseHandle.argtypes=[W.HANDLE]

def same_app_descendants(parent):
    handle=k.CreateToolhelp32Snapshot(2,0)
    if handle==C.c_void_p(-1).value: raise C.WinError(C.get_last_error())
    current=Process(); current.dwSize=C.sizeof(current)
    try:
        found=[]
        valid=k.Process32FirstW(handle,C.byref(current))
        while valid:
            if current.name.lower()==exe.name.lower(): found.append((current.pid,current.parent))
            valid=k.Process32NextW(handle,C.byref(current))
        own=[parent]
        for _ in found:
            own.extend(pid for pid,ppid in found if ppid in own and pid not in own)
        return own
    finally: k.CloseHandle(handle)

def stop_child(pid):
    synchronize, terminate = 0x00100000, 0x0001
    signaled, timeout = 0, 0x102
    handle = k.OpenProcess(synchronize | terminate, False, pid)
    if not handle:
        if C.get_last_error() == 87:  # ERROR_INVALID_PARAMETER: the process has exited
            return
        raise C.WinError(C.get_last_error())
    try:
        if k.WaitForSingleObject(handle, 0) == timeout and not k.TerminateProcess(handle, 1):
            error = C.get_last_error()
            if k.WaitForSingleObject(handle, 0) != signaled:
                raise C.WinError(error)
        if k.WaitForSingleObject(handle, 8000) != signaled:
            raise RuntimeError(f'EXE QA PID {pid} chưa nhả tài nguyên sau khi dừng')
    finally:
        k.CloseHandle(handle)

startup=subprocess.STARTUPINFO()
startup.dwFlags|=subprocess.STARTF_USESHOWWINDOW
startup.wShowWindow=0
smoke_log=work/'exe-smoke.log'
smoke_log.write_text('Đang kiểm tra app-image.\n',encoding='utf8')
with (work/'exe-runtime-stdout.log').open('wb') as out, (work/'exe-runtime-stderr.log').open('wb') as err:
    p=subprocess.Popen([str(exe)],cwd=exe.parent,env=env,startupinfo=startup,stdout=out,stderr=err)
    runtime=[]
    try:
        time.sleep(5)
        runtime=same_app_descendants(p.pid)
        journal=[]
        for pid in reversed(runtime):
            jcmd=shutil.which('jcmd')
            result=subprocess.run([jcmd,str(pid),'Thread.print'],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,encoding='utf8',errors='replace',timeout=9)
            journal.append(f'PID {pid}\n{result.stdout}')
            if any(name in result.stdout for name in ('PlatformerView.render','GearsmithGame.render','Lwjgl3Application.loop','Lwjgl3Window.update')):
                render_pid=pid
                break
        else: raise RuntimeError(f'Không đọc được render stack của EXE, những PID đã thử: {runtime}')
    finally:
        if 'journal' in locals(): (work/'exe-runtime-threads.log').write_text('\n'.join(journal),encoding='utf8')
        try:
            for child in reversed(runtime[1:]):
                stop_child(child)
        finally:
            if p.poll() is None:
                p.terminate()
            p.wait(timeout=8)
    msg=f'PASS EXE PID {render_pid}, vòng render LWJGL3 từ JVM của app-image.'
    smoke_log.write_text(msg+'\n',encoding='utf8')
    print(msg,flush=True)
