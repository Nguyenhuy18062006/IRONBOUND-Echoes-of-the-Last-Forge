from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from pathlib import Path
from collections import Counter
import csv, hashlib, json, os, re, shutil, subprocess, sys, tempfile, zipfile

import cv2
from PIL import Image, ImageDraw


script_dir = Path(__file__).resolve().parent
root = script_dir.parents[1]
work = Path(os.environ.get('IRONBOUND_QA_WORK', root / 'build/handoff/r531-review-work')).resolve()
raw = work / 'raw'
qa = root / 'build/r531-qa'
old = root / 'build/r53-visual'
name = 'IRONBOUND_R531_QA_REVIEW'
bundle = work / 'deliverable' / name
archived_zip = root / 'build/handoff' / (name + '.zip')
zip_path = Path(os.environ.get('IRONBOUND_QA_OUTPUT', root / 'build/qa/r531' / (name + '.zip'))).resolve()
sections = '01_DASH 02_IDLE 03_MOVEMENT 04_COMBAT 05_SKILLS 06_ENEMIES_BOSSES 07_SHADER_LIGHTING 08_UI_ENVIRONMENT 09_PERFORMANCE 10_TECHNICAL_REPORTS 11_ASSET_AUDIT'.split()
heroes = ['Smith', 'Runebound Warrior', 'Rogue Gunner', 'Gadgeteer']
keys = ['smith','runebound','rogue','gadgeteer']
families = ['Native','Bow','Magic']
jobs = []
media = {}


def ffmpeg_path():
    configured = os.environ.get('IRONBOUND_QA_FFMPEG') or shutil.which('ffmpeg')
    if configured:
        return configured
    bundled = next((work/'video-tools/imageio_ffmpeg/binaries').glob('ffmpeg-*.exe'), None)
    if bundled:
        return str(bundled)
    raise SystemExit('Cần FFmpeg trong PATH hoặc IRONBOUND_QA_FFMPEG.')


def read(p):
    b = Path(p).read_bytes()
    if b.startswith((b'\xff\xfe',b'\xfe\xff')): return b.decode('utf-16', errors='replace')
    return b.decode('utf-8-sig', errors='replace')


def j(p): return json.loads(read(p))
def output(s, filename):
    p = bundle / sections[s-1] / filename
    p.parent.mkdir(parents=True, exist_ok=True)
    return p


def write(p, content):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(content.rstrip()+'\n', encoding='utf-8')


def csv_file(p, header, rows):
    with p.open('w', encoding='utf-8-sig', newline='') as f:
        w=csv.writer(f); w.writerow(header); w.writerows(rows)


def git(*args):
    return subprocess.check_output(['git',*args], cwd=root, text=True, encoding='utf-8').strip()


def cleaned(text):
    text=re.sub(r'(?i)(?:[A-Z]:[/\\])project[/\\]GamePixel', '<WORKSPACE>', text)
    text=re.sub(r'(?i)C:[/\\]Users[/\\][^/\\\r\n]+', '<USER_HOME>', text)
    return text


def copy(src, dst):
    if src.suffix.lower() in {'.md','.log','.txt'}: write(dst, cleaned(read(src)))
    else: shutil.copyfile(src,dst)


def video(s,n,sources,desc,start=None,end=None,slow=False,stack=None):
    p=output(s,n+'.mp4'); media[p.relative_to(bundle).as_posix()]=desc
    sources=sources if isinstance(sources,list) else [sources]
    jobs.append((p,sources,start,end,slow,stack))


def encode(job):
    p, sources, start, end, slow, stack=job
    args=['-hide_banner','-loglevel','error','-nostdin','-y','-filter_threads','1','-filter_complex_threads','1']
    for src in sources: args+=['-threads','1','-i',str(src)]
    window=[]
    if start is not None: window.append(f'start_frame={start}')
    if end is not None: window.append(f'end_frame={end}')
    filt=('trim='+':'.join(window)+',') if window else ''
    filt+=('setpts=4*(PTS-STARTPTS)' if slow else 'setpts=PTS-STARTPTS')
    if stack:
        parts=[f'[{i}:v]{filt}[p{i}]' for i in range(len(sources))]
        inputs=''.join(f'[p{i}]' for i in range(len(sources)))
        combine='hstack=inputs=3:shortest=1' if stack=='three' else 'xstack=inputs=4:layout=0_0|w0_0|0_h0|w0_h0:shortest=1'
        args+=['-filter_complex',';'.join(parts+[inputs+combine+'[review]']),'-map','[review]']
    else: args+=['-map','0:v:0','-vf',filt]
    args+=['-an','-map_metadata','-1','-c:v','libx264','-threads','2','-preset','veryfast','-crf','24','-pix_fmt','yuv420p','-movflags','+faststart']
    if slow: args+=['-r','15']
    ffmpeg=ffmpeg_path()
    subprocess.run([str(ffmpeg),*args,str(p)],check=True)


def phases(log): return {int(i):int(f) for i,f in re.findall(r'^REPLAY_PHASE (\d+) (\d+)',log,re.M)}
def clip(folder): return raw / folder / 'playback.mp4'
def log(folder): return '\n'.join(read(raw / folder / 'input.log').splitlines())


def clip_timestamp(raw_frame, trim_start, trim_end, capture_fps, playback_rate=1):
    assert trim_start <= raw_frame < trim_end, (raw_frame, trim_start, trim_end)
    clip_frame = raw_frame - trim_start
    return clip_frame, clip_frame * 1000 / capture_fps / playback_rate


def dash():
    for name in ['AB-1x','AB-025x','R53-R531-1x','R53-R531-025x']:
        video(1,name,qa/'dash'/f'{name}.mp4','Đối chiếu ngang hai replay từ runtime, có các chương VFX và hướng ghi trong ảnh.')
    rows=[]
    for h,hero in enumerate(heroes):
        data=log(f'dash-metrics-{h}'); assert 'PASS dash' in data
        cases={int(a):[b,c,d,e,f] for a,b,c,d,e,f in re.findall(r'^DASH_CASE (\d+) (\w+) (\w+) (\w+) (\w+) (\S+)',data,re.M)}
        origins={}
        for line in data.splitlines():
            if not line.startswith('DASH_TICK '): continue
            _, case,tick,x,y,v,grounded,invul,stamina,event,pose,particles,anim=line.split()[:13]
            case,tick=int(case),int(tick)
            if tick==0: origins[case]=float(x)
            index=pose if anim!='-' else 'N/A'
            rows.append([hero,case,*cases[case],tick,f'{tick*1000/120:.3f}',x,y,v,index,anim,grounded,invul,stamina,event,particles,f'{abs(float(x)-origins[case]):.6f}'])
    head='class,case,variant,type,direction,vfx,atlas_clip,tick,timestamp_ms,x,y,vx_px_s,animation_frame,animation,grounded,invulnerability,stamina,dodge_event,surface_particles,displacement_px'.split(',')
    assert len(rows)==1600
    csv_file(output(1,'DASH_METRICS.csv'),head,rows)
    csv_file(output(1,'DASH_MILESTONES.csv'),head,[r for r in rows if r[7]%3==0])
    copy(qa/'dash/ground-sequence.jpg',output(1,'ground-sequence.jpg'))


def idle():
    periods=((2.30,2.08,1.92,2.18),(1.48,1.26,1.24,1.40),(1.21,1.09,.98,1.12))
    assets=root/'frontend/assets'
    r5=j(assets/'r5/assets.json'); base=j(assets/'r521/art.json'); extension=j(assets/'r522/art.json'); new=j(assets/'r53/art.json')
    pres=j(assets/'r521/presentation.json')['heroBindings']; extra=j(assets/'r522/bindings.json'); latest=j(assets/'r53/bindings.json')['heroBindings']
    all_assets=base['assets'] | extension['assets'] | new['assets']
    sheet=Image.new('RGB',(970,12*174),'#191920'); pen=ImageDraw.Draw(sheet); rows=[]
    for h,hero in enumerate(heroes):
        assert 'PASS idle' in read(qa/f'idle/{h}/input.log')
        video(2,keys[h]+'-idle',qa/f'idle/{h}/playback.mp4',f'{hero}. Native 00:00, Bow 00:11.333, Magic 00:19.333, cảnh giác 00:27.333. Kiệt sức từ 00:08 với fixture 8 thể lực.')
        for f,fam in enumerate(families):
            group=keys[h]+'/'+fam.lower()
            binding=next((d.get(group,{}).get('idle') for d in (latest,pres,extra,base['bindings']['sharedWeapons']) if d.get(group,{}).get('idle')),None)
            if binding:
                id=binding['asset']; action=binding['clip']; a=all_assets[id]; indices=a['clips'][action]['frameIndices']; scale=116/a['standingHeight']; frames=[]
                if 'sequence' in binding: indices=[indices[i] for i in binding['sequence']]
                for ix in indices:
                    p,x,y,w,hx,px,py,l,top,r,bottom=a['frames'][ix]; page=a['textures'][p]
                    path=assets/(page if page.startswith(('r522/','r53/')) else 'r521/'+page)
                    frames.append((ix,path,x,y,w,hx,px,py,bottom))
            else:
                id='hero.'+group; action='idle'; frames=[]
                for ix,rec in enumerate(r5['groups'][id]['actions']['idle']['frames']):
                    x,y,w,hx=rec['rectPx']; px,py=rec['pivotPx']; _,top,_,bottom=rec['alphaBounds64Px']
                    if ix==0: scale=116/(bottom-top)
                    frames.append((ix,assets/'r5'/r5['textures'][rec['texture']],x,y,w,hx,px,py,bottom))
            assert len(frames)==4,(hero,fam)
            line=(h*3+f)*174;pen.text((7,line+20),hero+' / '+fam,fill='white')
            for slot,(ix,path,x,y,w,hx,px,py,bottom) in enumerate(frames):
                for m,mode in enumerate(('normal','combat','exhausted')):
                    period=periods[m][h]*1000
                    rows.append([hero,fam,mode,slot,ix,id,action,path.relative_to(assets).as_posix(),period,[.27,.22,.21,.30][slot]*period,px,py,bottom-py,round((bottom-py)*scale,3)])
                with Image.open(path) as image:
                    crop=image.convert('RGBA').crop((x,y,x+w,y+hx)); use=min(scale,150/w,138/hx)
                    size=(round(w*use),round(hx*use));crop=crop.resize(size,Image.Resampling.NEAREST)
                    left=180+slot*192; top=line+145-round(py*use)
                    sheet.paste(crop,(left+24,top),crop);pen.line((left,line+145,left+172,line+145),fill='#947e5f');pen.text((left,line+150),f'Slot {slot} / atlas {ix}',fill='white')
    sheet.save(output(2,'idle-atlas-contact-sheet.png'))
    copy(qa/'idle/idle-sequence.jpg',output(2,'idle-runtime-sequence.jpg'))
    csv_file(output(2,'IDLE_FRAMES.csv'),'class,weapon,mode,slot,atlas_frame,asset_id,animation,atlas,cycle_ms,slot_nominal_ms,pivot_x_atlas_px,pivot_y_atlas_px,alpha_bottom_minus_pivot_atlas_px,alpha_bottom_minus_pivot_runtime_px'.split(','),rows)
    video(2,'four-heroes-native-8s',[qa/f'idle/{i}/playback.mp4' for i in range(4)],'Normal Idle cùng Trại. Smith, Runebound, Rogue, Gadgeteer theo thứ tự trái trên sang phải dưới.',end=480,stack='four')


def combat_movement():
    matrix=[]; metrics=[]; skill_rows=[]; charge_rows=[]; impact_timeline=[]
    for h,hero in enumerate(heroes):
        for w,fam in enumerate(families):
            case=f'matrix-{h}-{w}'; data=log(case); p=phases(data); src=clip(case)
            rows=[x.split()[1:] for x in data.splitlines() if x.startswith('COMBAT_FRAME ')]
            poses=sorted(set(re.findall(r'^POSE combo=(\d+)',data,re.M))); passed=poses==['1','2','3'] and re.search(r'^PASS ',data,re.M)
            n=f'{h*3+w+1:02}-{keys[h]}-{fam.lower()}'
            video(4,n+'-1x',src,f'{hero} / {fam}. Đòn mở trúng mục tiêu, quay lại Hầm, chuỗi combo, thử tích lực, đòn trên không và đỡ.',p[8],p[10])
            capture=cv2.VideoCapture(str(src)); capture_fps=capture.get(cv2.CAP_PROP_FPS); capture.release()
            assert abs(capture_fps-60)<0.01, f'{src}: cần PTS nguồn để quy đổi video không ghi 60 Hz'
            impacts=[b for a,b in zip(rows,rows[1:]) if a[0]==b[0] and int(a[5])>int(b[5])]
            for impact in impacts:
                raw_frame=int(impact[1])
                clip_frame,clip_ms=clip_timestamp(raw_frame,p[8],p[10],capture_fps)
                impact_timeline.append([n+'-1x.mp4',raw_frame,p[8],clip_frame,f'{clip_ms:.3f}',1,capture_fps])
            charge_start=re.search(r'^MOTION charge (\d+)$',data,re.M)
            charge_release=re.search(r'^MOTION heavy (\d+)$',data,re.M)
            charged=bool(charge_start and charge_release and p[8]<=int(charge_start[1])<int(charge_release[1])<p[10])
            if charged:
                charge_rows.append([n,n+'-1x.mp4',int(charge_start[1])-p[8],int(charge_release[1])-p[8],'PASS','Replay combo qua input R'])
            else:
                charge_case=f'charge-{h}-{w}'
                if clip(charge_case).is_file():
                    charge_log=log(charge_case)
                    start=re.search(r'^CHARGE_START (\d+)$',charge_log,re.M)
                    release=re.search(r'^HEAVY_RELEASE (\d+)$',charge_log,re.M)
                    charged=bool(start and release and re.search(r'^PASS charged$',charge_log,re.M))
                    suffix=n+'-charged-fixture'
                    video(4,suffix,clip(charge_case),f'{hero} / {fam}. Input R và VFX bật. Harness đưa địch vào tầm khi nhả đòn. Mốc trạng thái trong CHARGED_COVERAGE.csv.')
                    events=re.findall(r'^(?:(?:CHARGE_START|TARGET_POSITION_FIXTURE|HEAVY_RELEASE) \d+|PASS charged|NOT_TESTED charged release)$',charge_log,re.M)
                    write(output(4,suffix+'.log'),'\n'.join(events))
                    charge_rows.append([n,suffix+'.mp4',start[1] if start else 'N/A',release[1] if release else 'N/A','PASS' if charged else 'NOT TESTED','Input R, đặt địch vào tầm tại frame 64'])
            air=any(any(action in z[3] for action in ('air_attack','air_combo','descending_attack')) for z in rows)
            guard=any(z[14]=='true' for z in rows)
            matrix.append([n,hero,fam,'PASS' if passed else 'FAIL',len(impacts),'PASS' if charged else 'NOT TESTED','PASS' if air else 'NOT TESTED','PASS' if guard else 'NOT TESTED'])
            prior=None; active=None
            def finish():
                if not active:return
                opening,last,hitframes,changes,release,peak=active
                stamp=lambda x:f'{x*1000/capture_fps:.3f}'
                start_raw_frame=int(opening[1])
                clip_frame,clip_ms=clip_timestamp(start_raw_frame,p[8],p[10],capture_fps)
                metrics.append([hero,fam,opening[3],opening[2],opening[0],start_raw_frame,p[8],clip_frame,f'{clip_ms:.3f}',1,opening[4],last[4],float(opening[12])*1000,
                    stamp(release-int(opening[1])) if release is not None else 'N/A','N/A','N/A',
                    sum(changes),len(changes),round(max(0,float(opening[6])-float(last[6])),3),max(0,int(opening[7])-int(last[7])),peak,
                    max(0,int(last[8])-int(opening[8])),';'.join(f'{clip_timestamp(x,p[8],p[10],capture_fps)[1]:.3f}' for x in hitframes),'Quan sát sau render 60 Hz'])
            for z in rows:
                if z[10]=='true' and (active is None or active[0][2]!=z[2] or active[0][0]!=z[0]):
                    finish(); active=[z,z,[],[],None,0]
                if active and (z[10]!='true' or active[0][0]!=z[0]): finish();active=None
                if active:
                    active[1]=z;active[5]=max(active[5],int(z[9]));
                    if z[15]=='true' and active[4] is None:active[4]=int(z[1])
                    if prior and z[0]==prior[0] and int(z[5])<int(prior[5]):active[2].append(int(z[1]));active[3].append(int(prior[5])-int(z[5]))
                prior=z
            finish()
            if w==0:
                video(3,keys[h]+'-camp-and-dungeon',src,f'{hero}. Trại, Đổi hướng, Run–Dash–Run, Jump–Dash, rồi Hầm với nhảy, leo và tụt bục.',0,p[9]+18)
                supplement=f'dash-attack-{h}'
                if clip(supplement).is_file():
                    video(3,keys[h]+'-dash-into-attack-fixture',clip(supplement),f'{hero}, Hầm. Fixture vị trí trước frame đầu. Sau khi dash dùng đòn thường. Đối chiếu log sự kiện thử nghiệm.')
                    write(output(3,keys[h]+'-dash-attack.log'),'\n'.join(re.findall(r'^(?:DASH|ATTACK) \d+',log(supplement),re.M)))
                if impacts:
                    i=int(impacts[0][1]); start=max(p[8],i-17); stop=min(i+19,p.get(15,p[10])); name=keys[h]+'-impact-025x'
                    video(4,name,src,'Đòn mở ở 0,25×. Replay lịch sử chuyển phòng ngay sau khi trúng, nên chỉ có phần trước lúc chuyển.',start,stop,True)
                    frame,ms=clip_timestamp(i,start,stop,capture_fps,0.25)
                    impact_timeline.append([name+'.mp4',i,start,frame,f'{ms:.3f}',0.25,capture_fps])
                for skill, onset in re.findall(r'^SKILL_ONSET (\S+) (\d+)',data,re.M):
                    frame=int(onset)
                    if not any(k[0]==skill for k in skill_rows):
                        captured=bool(re.search(r'^MOTION skill '+re.escape(skill)+r' ',data,re.M))
                        local=[z for z in rows if z[16]==skill]; binding=next((z[3] for z in local if z[3]!='-'),'base R5 / xem video')
                        video(5,skill,src,f'{hero}, {skill}. Kích hoạt bằng input, các cờ kiểm thử và số đo ở SKILL_COVERAGE.csv.',max(0,frame-15),min(p[10],frame+66))
                        damage=sum(int(a[5])-int(b[5]) for a,b in zip(rows,rows[1:]) if a[0]==b[0] and frame<=int(b[1])<frame+40 and int(b[5])<int(a[5]))
                        skill_rows.append([skill,hero,frame,binding,'PASS' if captured else 'NOT TESTED',damage,'NOT TESTED','Riposte sử dụng chuột đặt cách 30 px' if 'riposte' in skill else 'Developer Mode; cấp thử L'])
    csv_file(output(4,'MATRIX_12.csv'),'id,class,weapon,combo_1_2_3,observed_hp_drop_events,charged_clip,air_attack_clip,guard_state'.split(','),matrix)
    csv_file(output(4,'CHARGED_COVERAGE.csv'),'id,video,charge_start_frame,heavy_release_frame,result,scope'.split(','),charge_rows)
    csv_file(output(4,'COMBAT_METRICS.csv'),'class,weapon,attack_animation_id,combo,phase,rawFrame,trimStartFrame,clipFrame,clipTimeMs,playbackRate,start_animation_frame,last_animation_frame,action_duration_ms,startup_observed_ms,active_window_ms,recovery_ms,observed_hp_drop,observed_hp_drop_event_count,observed_stamina_delta,observed_ammo_delta,peak_sampled_hitstop_ticks,net_projectile_delta,impactClipTimeMs,provenance'.split(','),metrics)
    csv_file(output(4,'IMPACT_TIMELINE.csv'),'video,rawFrame,trimStartFrame,clipFrame,clipTimeMs,playbackRate,captureFps'.split(','),impact_timeline)
    csv_file(output(5,'SKILL_COVERAGE.csv'),'skill,class,source_frame,observed_animation,cast_and_cooldown,observed_hp_drop_near_cast,multiple_target_coverage,fixture'.split(','),skill_rows)
    for n in ['debug-0','debug-2']:
        for p in sorted((raw/n).glob('contact-*.png')):copy(p,output(4,'debug/'+n+'-'+p.name))
    write(output(4,'METRICS_NOTES.md'),'''# Đọc telemetry combat

CSV lấy mẫu sau render 60 Hz, gồm hai tick mô phỏng mỗi khung. HP giảm và đạn tồn tại là quan sát theo khung. Projectile có thể trúng sau khi cửa sổ đòn đã kết thúc. Các cột net delta mô tả chênh lệch giữa mẫu đầu và cuối của nhóm, không tương đương tổng chi phí hay tổng số đạn đã sinh. N/A giữ nguyên ở các cửa sổ active/recovery chưa đo đủ. `PlatformCombat.java` khai báo buffer 125 ms và cộng thêm 200 ms cho liên kết sau max(thời lượng đòn, cooldown). Bản ghi `raw-*.log` cho phép kiểm lại.

Ảnh `debug/` bật F4. Overlay cho biết collider hiện có, socket ứng viên, frame và vùng cảnh báo. Điểm chạm chính xác, projectile origin và hitbox active cùng từng tick chưa được overlay riêng. Video 12 tổ hợp giữ overlay tắt.''')
    return matrix,skill_rows


def enemies_and_lighting():
    data=log('enemy-0')
    rows=re.findall(r'^ENEMY_CASE (\S+) (\d+) (\d+)',data,re.M)
    assert len(rows)==9
    video(6,'nine-enemies-first-attack',clip('enemy-0'),'F10 lần lượt chọn chín địch ở HP chuẩn. Bắt đầu từ pose nghỉ, tiến vào tầm đánh và xem cảnh báo, active/recovery đầu.')
    csv_file(output(6,'ENEMY_CHAPTERS.csv'),['enemy','frame','time_sec','max_hp','scope'],[(n,f,f'{int(f)/60:.3f}',hp,'first attack at canonical HP') for n,f,hp in rows])
    if clip('boss-fixture').is_file():
        video(6,'final-guardian-phase-fixture',clip('boss-fixture'),'Fixture Developer Mode cho Guardian, giảm HP boss còn 20% và đặt vị trí người chơi. Log phân biệt pha và tử trận thực tế.')
        copy(raw/'boss-fixture/input.log',output(6,'guardian-fixture.log'))
    for p in sorted((raw/'enemy-0').glob('*.png')):copy(p,output(6,'frames/'+p.name))
    copy(raw/'enemy-0/input.log',output(6,'nine-enemies.log'))
    shader_rows=[]
    for h,hero in enumerate(heroes):
        names=[f'shader-{h}-{m}' for m in ['off','lite','lit']]
        video(7,keys[h]+'-off-lite-lit',[clip(n) for n in names],f'{hero}, OFF trái, LITE giữa, LIT phải. Cùng replay Trại và Hầm.',9,490,stack='three')
        for moment in ['shader-camp-mode','shader-room','impact']:
            imgs=[Image.open(raw/n/f'{moment}.png').convert('RGB') for n in names]
            canvas=Image.new('RGB',(2880,566),'#15151c');pen=ImageDraw.Draw(canvas)
            for k,im in enumerate(imgs):
                canvas.paste(im,(k*960,26));pen.text((k*960+14,8),['OFF','LITE','LIT'][k],fill='white')
            canvas.save(output(7,keys[h]+'-'+moment+'.png'))
        for mode,n in zip(['OFF','LITE','LIT'],names):
            data=log(n); selected=re.search(r'^REPLAY_PHASE 2 \d+ (\w+)',data,re.M)
            shader_rows.append([hero,mode,selected.group(1) if selected else 'UNKNOWN','PASS' if selected and selected.group(1)==mode and re.search(r'^PASS ',data,re.M) else 'FAIL', 'r53/light/' in data])
            write(output(7,n+'.log'),'\n'.join(x for x in data.splitlines() if re.search('shader|/light/|^PASS|REPLAY_PHASE',x)))
    csv_file(output(7,'SHADER_MATRIX.csv'),['class','requested','renderer_mode','mode_and_replay','material_texture_loaded'],shader_rows)
    return shader_rows


def ui():
    for size in (960,1280,1920):
        for png in sorted((raw/f'menu-{size}').glob('*.png')): copy(png,output(8,f'platformer-{size}/'+png.name))
    rooms=qa/'combat/campaign-r5-fixture'
    for n in ['intro','awakening','pause','inventory','forge','settings','journal','map']:
        copy(rooms/f'{n}.png',output(8,'campaign-R5-fixture/'+n+'.png'))
    copy(raw/'enemy-0/enemy.final_forge_guardian-warning.png',output(8,'boss-hud.png'))
    for n in ['room','jump','dash','run']: copy(qa/f'web/clean/{n}.png',output(8,'webgl/'+n+'.png'))
    write(output(8,'SCOPE.md'),'''# Giao diện

Các thư mục `platformer-*` lấy ảnh trực tiếp ở 960×540, 1280×720 và 1920×1080. `campaign-R5-fixture` là renderer chiến dịch R5 đang nằm trong checkpoint, với HP/XP thử nghiệm. Forge, inventory, map, journal và intro trong nhóm này thuộc đường chạy đó. Giao diện Equipment riêng, Skill Menu và Tutorial chi tiết chưa có ảnh chứng minh trong gói. Boss HUD lấy từ phòng developer.''')


def reports():
    for n in ('PROGRESS_R53.md','QA_R53.md','MISSING_ART_R53.md','ARCHITECTURE.md','HANDOVER_R53.md'):
        copy(root/'docs'/n,output(10,n))
    for n in ('clean-build.log','clean-desktop.log','windows-final-stacks.txt'):
        copy(qa/n,output(10,n))
    copy(qa/'web/clean/result.log',output(10,'clean-webgl.log'))
    for h in range(4):
        for w in range(3): copy(raw/f'matrix-{h}-{w}/input.log',output(10,f'telemetry/raw-{h}-{w}.log'))
    for n in ('R531ReviewCapture.java','ReviewScenes.java','ReviewBench.java','ReviewCharge.java','package_review.py'):
        copy(script_dir/n,output(10,'qa-harness/'+n))
    last=read(qa/'git-verification.txt')
    write(output(10,'GIT_STATUS.txt'),f'Branch {git("branch","--show-current")}\nHEAD {git("rev-parse","HEAD")}\n\n{last}\nGit status\n{git("status","--short","--branch")}\n\nGit diff stat (uncommitted)\n{git("diff","--stat")}\n\nCheckpoint file stat\n{git("diff","--stat","origin/r521/architecture-refactor..HEAD")}\n')
    src=root/'frontend/core/src/main/java/gearsmith/game'
    selected=[]
    for patterns in ('presentation/*.java','assets/R521Assets.java','assets/R5Assets.java','platformer/*.java','scene/PlatformerView.java','combat/DungeonEncounter.java','combat/DodgeAction.java','combat/ClassActions.java','combat/EnemyAttack.java'):
        selected.extend(src.glob(patterns))
    asset=root/'frontend/assets'
    for pattern in ('r53/*.json','r53/air/layers.json','r53/shaders/*','r521/presentation.json','r521/layouts.json','r522/attacks.json','r522/bindings.json','exploration/scenes.json'):
        selected.extend(asset.glob(pattern))
    for p in selected:
        if p.is_file():copy(p,output(10,'source/'+p.relative_to(root).as_posix()))
    copy(root/'docs/CLEANUP_R53.md',output(11,'CLEANUP_R53.md'))
    copy(qa/'asset-audit/verify-r531.json',output(11,'VERIFY_R531.json'))
    catalog=j(qa/'asset-audit/classified.json')
    relevant=[x for x in catalog['items'] if x['path'].startswith('frontend/assets/')]
    csv_file(output(11,'RUNTIME_ASSET_CATALOG.csv'),['path','snapshot_status','bytes','tracked','exists_now'],[(x['path'],x['status'],x['bytes'],x['tracked'],(root/x['path']).is_file()) for x in relevant])
    csv_file(output(11,'DUPLICATES.csv'),['sha256','path'],[(sha,p) for sha,paths in catalog['DUPLICATE'].items() for p in paths if p.startswith(('frontend/assets/','frontend/art-source/'))])
    before=j(old/'inventory-before.json'); after=j(qa/'asset-audit/workspace-final.json')
    csv_file(output(11,'DIRECTORY_SIZES.csv'),['path','before_bytes','checkpoint_after_bytes'],[(k,before['directoryBytes'].get(k,''),after['directoryBytes'].get(k,'')) for k in sorted(set(before['directoryBytes'])|set(after['directoryBytes'])) if k=='.' or len(Path(k).parts)<=2])
    csv_file(output(11,'TOP_30_FILES.csv'),['path','snapshot_before_bytes'],sorted(before['files'].items(),key=lambda kv:-kv[1])[:30])
    for src_name, folder in [('cleanup-a-removed.json',old),('cleanup-generated.json',qa),('cleanup-stage-final.json',qa)]:
        vals=j(folder/src_name)
        csv_file(output(11,src_name.replace('.json','.csv')),['path','bytes'],[(a['path'],a['bytes']) for a in vals])
    write(output(11,'LEGACY.md'),'''# Phạm vi rà tài nguyên

`frontend/assets/characters/smith-motion.png` còn được phòng thử F2 sử dụng. Build Windows, installDist và Web standalone của checkpoint lọc atlas này. `frontend/assets/exploration/main-menu.png` đã xóa ở commit R5.3.1. Số liệu thư mục dùng hai snapshot gốc có thời điểm trong CLEANUP. Danh mục ghi nguyên nhãn snapshot để reviewer phân biệt runtime, fallback, prototype và mục chưa xác định. Các danh sách là bằng chứng rà soát tài nguyên, không phải danh sách ảnh cần đóng gói.''')


def performance():
    rows=[]; hw=[]
    header='shader,scenario,frames,sampled_seconds,average_fps,low_1pct_fps,min_fps,frame_p50_ms,frame_p95_ms,frame_p99_ms,cpu_render_p95_ms,gl_draw_calls_per_frame,gl_texture_binds_per_frame,heap_sample_max_bytes,managed_textures,rgba8_texture_estimate_mib,max_surface_particles,max_live_enemies,sampled_attack_or_skill_events,fixture_health_restores,gc_collection_ms,room_transition_mean_ms'.split(',')
    for mode in ['OFF','LITE','LIT']:
        p=raw/f'perf-{mode}.log'
        if not p.is_file():continue
        good=[ln for ln in read(p).splitlines() if ln.startswith(('BENCH|','HW|'))]
        for line in good:
            if line.startswith('HW|'): hw.append(line.split('|')[1:])
            else: rows.append(['N/A' if x=='NaN' else x for x in line.split('|')[1:]])
        write(output(9,f'bench-{mode}.log'),'\n'.join(good))
    csv_file(output(9,'PERFORMANCE.csv'),header,rows)
    for m in ('off','lite','lit'):
        write(output(9,f'checkpoint-{m}.log'),'\n'.join(x for x in read(qa/f'performance/{m}.log').splitlines() if x.startswith(('PERF','PASS'))))
    system=hw[0] if hw else ['Windows', 'N/A', 'N/A', 'NVIDIA GeForce RTX 4060 Laptop GPU', 'N/A','N/A']
    ram=f'{int(system[5])/1073741824:.2f} GiB' if system[5].isdigit() else 'N/A'
    write(output(9,'HARDWARE.txt'),f'CPU 13th Gen Intel Core i7-13620H (Windows registry)\nGPU / renderer {system[3]}\nRAM vật lý {ram}\nOS {system[0]}\nJava {system[1]}\nlibGDX 1.13.1\nOpenGL {system[2]}\nLuồng logic {system[4]}\n960x540, VSync off, foreground cap 60, Desktop LWJGL3 developer preview, OFF / LITE / LIT\n')
    idle_rows=[r for r in rows if r[1]=='camp_idle']
    table='\n'.join(f'| {r[0]} | {r[3]} | {r[4]} | {r[6]} | {r[8]} | {r[9]} | {r[11]} |' for r in idle_rows)
    write(output(9,'PERFORMANCE.md'),f'''# Đo hiệu năng

| Shader | Số giây mẫu idle | FPS TB | FPS min | p95 cadence ms | p99 cadence ms | GL draw/frame |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
{table}

Cùng chuỗi input và delta logic 60 Hz cho ba chế độ. Đo riêng sau lúc ghi video, dùng GLProfiler và bỏ 120 frame đầu mỗi cảnh. Idle lấy 1.800 frame, các ca chẩn đoán lấy 300 frame mỗi ca. FPS sử dụng khoảng cách callback thực tế có limiter 60, p95 CPU riêng bao quanh game.render. 1% low là nghịch đảo trung bình 1% khoảng frame chậm nhất. GL texture binds đếm lệnh bind, không đo unique switches. Heap là mẫu lớn nhất lấy định kỳ. RGBA8 là ước tính từ texture managed; không phải VRAM đo trực tiếp. GC là tổng collection time qua MXBeans; phân bố pause N/A. Hạt chỉ đếm hạt tiếp xúc sàn. Thời gian chuyển phòng từ callback có F3, bao gồm vẽ frame đầu; thời gian tải riêng N/A. Các ca giao chiến dùng fixture vị trí và giữ người chơi đủ HP để đo. Đếm event theo mẫu nên có thể hụt sự kiện tick lẻ. Đọc `sampled_attack_or_skill_events`; nếu bằng 0 thì không suy luận hiệu năng của hiệu ứng tương ứng. Các log checkpoint cũ cung cấp thêm p95 CPU từ replay Smith 534 frame.
''')
    return idle_rows


def index(matrix, skills, shaders, perf):
    text_table='\n'.join('| '+' | '.join(map(str,r))+' |' for r in matrix)
    media_list='\n'.join(f'- [{p}]({p}) · {d}' for p,d in sorted(media.items()))
    latest=min((p.stat().st_mtime for p in raw.rglob('playback.mp4')),default=0)
    end=max((p.stat().st_mtime for p in raw.rglob('playback.mp4')),default=0)
    date=lambda s: datetime.fromtimestamp(s,timezone.utc).strftime('%Y-%m-%d %H:%M UTC')
    shader_table='\n'.join(f'| {h} | '+ ' | '.join(next(r[3] for r in shaders if r[:2]==[h,m]) for m in ('OFF','LITE','LIT'))+' |' for h in heroes)
    perf_table='\n'.join(f'| {r[0]} | {r[4]} | {r[8]} | {r[9]} |' for r in perf)
    write(bundle/'README.md',f'''# IRONBOUND R5.3.1 · Bằng chứng nghiệm thu

Desktop LWJGL3 trên Intel Core i7-13620H và RTX 4060 Laptop. Build runtime `3b45f342aced8e65c45069cf44b7bc7695f9d102`, HEAD tài liệu `07305cdda46e3edc8e8b96e5fe5b655f80033249`, nhánh `r521/architecture-refactor`. Ghi bổ sung trong khoảng {date(latest)} đến {date(end)}. Các video dash/idle gốc và một số ảnh Web, chiến dịch R5 lấy từ checkpoint trước đó có cùng build runtime; R5.3 là baseline được ghi tên ngay trên video đối chiếu. Bản benchmark chạy riêng, xem [cấu hình và phương pháp](09_PERFORMANCE/PERFORMANCE.md).

## Thứ tự xem

1. `01_DASH` xem A/B 1×, sau đó 0,25×. Đọc `DASH_MILESTONES.csv` cho chín mốc 0–200 ms. Nên giữ A làm lựa chọn tạm vì phân bố quãng đường trong 50 ms đầu ít bùng hơn. B vẫn phù hợp nếu reviewer muốn phản hồi lao đầu dứt khoát hơn. Quyết định chốt A/B đang chờ review.
2. `02_IDLE` xem bốn nhân vật song song rồi kiểm từng vũ khí. `03_MOVEMENT` nối Trại và Hầm. Dash sang đòn thường có clip fixture vị trí, tách khỏi ma trận chính.
3. `04_COMBAT` xem 12 tổ hợp, sau đó slow motion vào điểm trúng và ảnh F4 riêng. `CHARGED_COVERAGE.csv` có mốc bắt đầu tích lực và nhả đòn theo frame, gồm video chính Native và clip bổ sung Bow/Magic. `05_SKILLS` có tám kỹ năng. `06_ENEMIES_BOSSES` ghi đòn mở HP chuẩn và ca fixture Guard cuối riêng.
4. `07_SHADER_LIGHTING` xem OFF, LITE, LIT theo thứ tự từ trái sang phải. `08_UI_ENVIRONMENT` phân biệt hai đường trình bày. `09_PERFORMANCE` đến `11_ASSET_AUDIT` ghi dữ liệu đo, trạng thái Git và phạm vi payload.

## Ma trận gameplay theo bằng chứng

| Tổ hợp | Lớp | Vũ khí | Combo 1–3 | Mẫu HP giảm | Có clip tích lực | Có clip đánh trên không | Có trạng thái đỡ |
| --- | --- | --- | --- | ---: | --- | --- | --- |
{text_table}

PASS chỉ áp dụng cột hoặc ca đã quan sát. FAIL dùng khi assertion của ca thất bại. BLOCKED dùng khi có trở ngại cụ thể. NOT TESTED dùng cho chứng cứ còn thiếu. NOT IMPLEMENTED dùng cho tính năng chưa có, ví dụ nhánh đòn dash-attack riêng; video dùng đòn thường sau dash. Parry/Riposte native có fixture tầm 30 px; parry/counter/hurt/knockback/death/respawn theo đủ 12 tổ hợp, boss đủ phase ở HP chuẩn, tác động đa mục tiêu và số đo active/recovery theo tick còn NOT TESTED. Fixture F7 là reset phòng thử. Từ hồ sơ này vẫn cần reviewer duyệt chất lượng chuyển động và combat trước cổng 19 cảnh.

## Shader

| Lớp | OFF | LITE | LIT |
| --- | --- | --- | --- |
{shader_table}

LIT sử dụng material khi clip có map, nhánh clip dùng chung có thể dùng shader Lite. File `SHADER_MATRIX.csv` ghi bằng chứng nạp texture material; log và ảnh cho thấy đoạn cụ thể. Ba chế độ đã chạy từ binary của checkpoint.

## Hiệu năng idle tại Trại

| Shader | FPS TB | p95 cadence ms | p99 cadence ms |
| --- | ---: | ---: | ---: |
{perf_table}

Các ca ngắn, chi phí CPU, giới hạn phép đo và cột N/A ở `09_PERFORMANCE`. Ca tải VFX nặng còn NOT TESTED do replay đo chưa bắt được sự kiện tấn công hoặc kỹ năng trong lượt đó. Bộ dữ liệu này dùng cho review, chưa là kết luận về hiệu năng phát hành.

## Danh sách video

{media_list}

Video dùng frame thật và không nội suy. Clip 0,25× dùng thời gian trình chiếu gấp bốn lần với ít frame phát mỗi giây. Các video nén phục vụ xem, replay nguồn còn trên máy. Ảnh runtime và contact sheet atlas có nhãn riêng.
''')


def assemble(skip_encoded=False):
    dash();idle();matrix,skills=combat_movement();shaders=enemies_and_lighting();ui();reports();perf=performance();index(matrix,skills,shaders,perf)
    pending=[job for job in jobs if not (skip_encoded and job[0].is_file())]
    print('Prepared',len(jobs),'videos, pending',len(pending),flush=True)
    with ThreadPoolExecutor(max_workers=3) as pool:
        for k,_ in enumerate(pool.map(encode,pending),1):
            if k%8==0 or k==len(pending):print('Encoded',k,flush=True)


def verify():
    ffmpeg=ffmpeg_path()
    if zip_path==archived_zip:
        raise SystemExit('Chọn đường dẫn đầu ra khác ZIP đã bàn giao.')
    zip_path.parent.mkdir(parents=True, exist_ok=True)
    manifest=output(10,'MEDIA_INDEX.csv')
    files=[p for p in sorted(bundle.rglob('*')) if p.is_file() and p!=manifest]
    assert all(any((bundle/key).iterdir()) for key in sections)
    media_rows=[]; shots=raw_shots=reports_count=source_count=0
    for p in files:
        ext=p.suffix.lower()
        assert ext in {'.mp4','.png','.jpg','.csv','.md','.log','.txt','.java','.py','.json','.vert','.frag'},p
        if ext=='.mp4':
            cap=cv2.VideoCapture(str(p));count=int(cap.get(cv2.CAP_PROP_FRAME_COUNT));fps=cap.get(cv2.CAP_PROP_FPS)
            assert cap.isOpened() and count>0 and fps>0,p
            code=int(cap.get(cv2.CAP_PROP_FOURCC)).to_bytes(4,'little').decode('ascii',errors='replace')
            assert code.lower() in {'h264','avc1'},(p,code)
            cap.release()
            media_rows.append([p.relative_to(bundle).as_posix(),count,fps,count/fps,p.stat().st_size])
        elif ext in {'.png','.jpg'}:
            with Image.open(p) as image:image.verify()
            shots+=1
            rel=p.relative_to(bundle).as_posix()
            if rel.startswith(('04_COMBAT/debug/','06_ENEMIES_BOSSES/frames/','08_UI_ENVIRONMENT/')):raw_shots+=1
        elif '/source/' in p.as_posix() or '/qa-harness/' in p.as_posix(): source_count+=1
        else:reports_count+=1
        if ext not in {'.mp4','.png','.jpg'}:
            raw_text=read(p)
            assert not re.search(r'(?i)(?:gh[pousr]_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|-----BEGIN [A-Z ]*PRIVATE KEY-----|C:[/\\]Users[/\\])',raw_text),p
    csv_file(manifest,['path','frames','fps','duration_sec','bytes'],media_rows)
    reports_count+=1
    files.append(manifest)
    partial=zip_path.with_suffix('.zip.partial')
    with zipfile.ZipFile(partial,'w') as z:
        for p in sorted(files):
            z.write(p,f'{name}/{p.relative_to(bundle).as_posix()}',zipfile.ZIP_STORED if p.suffix in {'.mp4','.png','.jpg'} else zipfile.ZIP_DEFLATED)
    verify_archive(partial, media_rows, ffmpeg)
    partial.replace(zip_path)
    with zip_path.open('rb') as f:digest=hashlib.file_digest(f,'sha256').hexdigest()
    data=dict(zip=str(zip_path),bytes=zip_path.stat().st_size,sha256=digest,videos=len(media_rows),duration=sum(r[3] for r in media_rows),images=shots,screenshots=raw_shots,reports=reports_count,source_files=source_count,files=len(files),crc='PASS',extraction='PASS',full_decode='PASS')
    write(work/'ZIP_VERIFICATION.json',json.dumps(data,ensure_ascii=False,indent=2))
    print(json.dumps(data,ensure_ascii=False),flush=True)


def verify_archive(path, media_rows=None, ffmpeg=None):
    ffmpeg = ffmpeg or ffmpeg_path()
    work.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=work,prefix='verify-') as td:
        dest=Path(td)
        with zipfile.ZipFile(path) as z:
            assert z.testzip() is None
            names=z.namelist()
            assert len(names)==len(set(names))
            assert all(x.startswith(name+'/') and '..' not in Path(x).parts and '\\' not in x for x in names)
            assert all(any(x.startswith(f'{name}/{section}/') for x in names) for section in sections)
            if media_rows is None:
                media_rows=[name_video(z.getinfo(x)) for x in names if x.lower().endswith('.mp4')]
            z.extractall(dest)
        def decode(row):
            p=dest/name/row[0]
            assert p.stat().st_size==row[4],p
            subprocess.run([str(ffmpeg),'-nostdin','-v','error','-xerror','-threads','2','-i',str(p),'-map','0:v:0','-f','null','-'],check=True)
        with ThreadPoolExecutor(max_workers=3) as pool: list(pool.map(decode,media_rows))
    with path.open('rb') as stream:
        digest=hashlib.file_digest(stream,'sha256').hexdigest()
    print(f'PASS {len(media_rows)} video, CRC, giải nén, SHA-256 {digest}',flush=True)


def name_video(entry):
    return [entry.filename.partition('/')[2], None, None, None, entry.file_size]


if __name__=='__main__':
    if len(sys.argv)==1 or sys.argv[1] in ('assemble','refresh'):assemble(len(sys.argv)>1 and sys.argv[1]=='refresh')
    if len(sys.argv)==1 or sys.argv[1] in ('verify','refresh'):verify()
    if len(sys.argv)>1 and sys.argv[1]=='verify-archive':verify_archive(Path(sys.argv[2]) if len(sys.argv)>2 else archived_zip)
