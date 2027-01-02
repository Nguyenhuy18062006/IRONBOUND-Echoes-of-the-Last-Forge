# Công cụ QA R5.3.1

Chạy bằng JDK của dự án, Python có OpenCV và Pillow, và bản `:lwjgl3:installDist` tại module Desktop. Công cụ mở LWJGL3 với dữ liệu thử và lưu kết quả vào `build/qa/r531/`. Mỗi lượt cần tên riêng để tránh ghi đè replay. `--hero` và `--weapon` lần lượt theo thứ tự lớp Smith, Runebound, Rogue, Gadgeteer và họ Native, Bow, Magic.

```powershell
python -X utf8 tools/qa/run_r531.py capture combo-smith --hero 0 --weapon 0
python -X utf8 tools/qa/run_r531.py capture dash-rogue --hero 2 --mode=--dash-metrics
python -X utf8 tools/qa/run_r531.py capture lighting-smith --mode=--r53-review-shader-lit
python -X utf8 tools/qa/run_r531.py charge bow-smith --weapon 1
python -X utf8 tools/qa/run_r531.py scene dash-attack-smith
python -X utf8 tools/qa/run_r531.py boss guardian-phase
python -X utf8 tools/qa/run_r531.py bench lit-performance --shader LIT
python -X utf8 tools/qa/run_r531.py idle532 smith-idle532 --hero 0 --weapon 0
python -X utf8 tools/qa/run_r531.py controls532 controls-1080p --width 1920
python -X utf8 tools/qa/run_r531.py gates532 gates-back-and-forth
python -X utf8 tools/qa/run_r531.py save532 save-and-continue
python -X utf8 tools/qa/run_r531.py capture combo-rogue-magic --hero 2 --weapon 2 --mode=--r53-review-combat-continuous-guard
python -X utf8 tools/qa/check_windows_exe.py
python -X utf8 tools/qa/run_web_smoke.py
python -X utf8 tools/qa/run_web_smoke.py --save --output build/qa/web-save
```

Chạy benchmark riêng ngoài lúc ghi video. `charge`, `scene` và `boss` có bố trí vị trí hoặc HP phục vụ bài thử, được ghi trong bộ bằng chứng QA. Video gốc ghi từ frame thật ở 60 Hz.

`save532` dùng tệp lưu trong thư mục riêng của lượt thử, mở lại ứng dụng từ tệp vừa ghi và thử từ chối phiên bản lỗi. Lượt Web dùng Chrome profile QA riêng và tải lại trang qua CDP. Ca Desktop đặt trước trạng thái quái, EXP và tài nguyên để kiểm giao dịch lưu và khôi phục.

Ca combo liên tục dùng thao tác bấm và nhả chuột trái. `--r53-review-combat-continuous-guard` và `--r53-review-combat-continuous-warden` chọn quái thử qua công cụ Developer và giữ HP gốc của quái. Log tách nhịp animation, thời điểm đòn phát và HP giảm. Khi đọc kết quả, `poses=7` là cả ba bit của ba nhịp đã bật. Cần đối chiếu thêm sát thương qua trace theo tick.

`--r53-review-combat-continuous-warden-recovery` cho Smith Native (`--hero 0`) và Gadgeteer Native (`--hero 3`) nhảy qua đòn đầu rồi đánh lúc hồi chiêu. Ca này yêu cầu `damage=7`, nghĩa là cả ba nhịp đều giảm HP của mục tiêu. Với projectile, mỗi lần giảm HP được ghép về nhịp đã phát dựa vào ID viên đạn.

Thêm `--trace-only` để lưu log khi chạy ma trận. Dòng `PROJECTILE_RELEASE` và `PROJECTILE_HIT` dùng cùng ID viên đạn. `capture --mode=--air-magic --hero 0 --weapon 2` lưu ảnh lúc bắn Magic trên không. `capture --mode=--enemies --trace-only` kiểm đòn mở ở HP chuẩn. Lượt `bench` nhận `--width 960|1280|1920` và ghi cadence, thời gian CPU, heap cùng số lần đổi cảnh trong log.

## Đòn chính, đòn phụ và phase boss

Sau `:lwjgl3:installDist`, chạy ở gốc dự án.

```powershell
$review = 'build/qa/enemy-attacks'
$libs = 'frontend/lwjgl3/build/install/lwjgl3/lib/*'
New-Item -ItemType Directory -Force $review | Out-Null
javac -encoding UTF-8 -cp $libs -d $review tools/qa/ReviewEnemyAttacks.java
java -cp "$review;$libs" ReviewEnemyAttacks
```

Có thể truyền đúng một ID như `enemy.final_forge_guardian` sau tên lớp Java. Replay chạy mô phỏng 120 Hz trong phòng cô lập với Smith cầm Cung cấp 7, 10, 14 hoặc 18 tùy đối thủ. Địch bắt đầu ở HP manifest. Log ghi từng ID đòn quan sát được theo phase, số nhịp, tọa độ vùng chạm và HP. Ca đạt khi đủ đòn, đủ phase theo manifest, địch về 0 HP và người chơi sống.

## Đỡ, parry, phản đòn và hồi sinh

```powershell
$review = 'build/qa/defense'
$libs = 'frontend/lwjgl3/build/install/lwjgl3/lib/*'
New-Item -ItemType Directory -Force $review | Out-Null
javac -encoding UTF-8 -cp $libs -d $review tools/qa/ReviewBench.java tools/qa/R531ReviewCapture.java tools/qa/ReviewPlatformDefense.java
java --enable-native-access=ALL-UNNAMED -cp "$review;$libs" ReviewPlatformDefense 0 1 "$review/smith-bow-left" --left --images
```

Tham số đầu lần lượt là lớp 0–3 và họ vũ khí 0–2. Mặc định nhân vật hướng phải. `--left` kiểm hướng trái và `--images` lưu frame đại diện. Ca thử bố trí người chơi và một chuột cách nhau 20 px ở sàn Hầm. Input chuột giữ đỡ, sau đó bấm đúng cửa sổ parry và phản đòn. Cả hai bên dùng HP và sát thương gốc. Sau phản đòn, địch tiếp tục tấn công tới khi nhân vật gục. F hồi sinh ở Trại và giữ lượng đạn.

## Trại, Hầm, Trại ở chỉ số khởi đầu

```powershell
$review = 'build/qa/opening'
$libs = 'frontend/lwjgl3/build/install/lwjgl3/lib/*'
New-Item -ItemType Directory -Force $review | Out-Null
javac -encoding UTF-8 -cp $libs -d $review tools/qa/ReviewBench.java tools/qa/R531ReviewCapture.java tools/qa/ReviewOpeningPlay.java
java --enable-native-access=ALL-UNNAMED -cp "$review;$libs" ReviewOpeningPlay hero.rogue "$review/rogue-bow" 960 1
```

Tham số lần lượt là ID lớp, thư mục đầu ra, chiều rộng và họ Native/Bow/Magic theo mã 0/1/2. Bài thử dùng menu Developer để chọn Bow/Magic ở Trại sau đó dùng các thao tác chơi bình thường. Lượt đạt khi nhặt nhật ký, leo hai thang, hạ cả ba chuột ở HP gốc, về Trại với đúng 54 XP và nghỉ để hồi HP. Mỗi lượt lưu các frame đại diện trong thư mục đầu ra.

## RPG Trại Tro Tàn

Dùng một thư mục mới cho từng lượt để QA khởi tạo túi đồ gốc. Bài Desktop bố trí tọa độ cạnh quầy, kho và lò rèn. Input Tab/F, giao dịch trong bảng và ghi bản lưu chạy qua vòng render LWJGL3.

```powershell
$review = 'build/qa/rpg-camp'
$libs = 'frontend/lwjgl3/build/install/lwjgl3/lib/*'
New-Item -ItemType Directory -Force $review | Out-Null
javac -encoding UTF-8 -cp $libs -d $review tools/qa/ReviewBench.java tools/qa/R531ReviewCapture.java tools/qa/ReviewControls532.java
java --enable-native-access=ALL-UNNAMED -cp "$review;$libs" ReviewControls532 "$review/desktop" 960 rpg
python -X utf8 tools/qa/run_web_smoke.py --forge --width 960 --output "$review/web"
```

Replay Desktop bố trí độ bền, nguyên liệu và seed trong ô QA để kiểm cường hóa, sửa chữa và hủy xác nhận qua giao diện. Dùng `1280` hoặc `1920` cho chiều rộng khác, mỗi lượt dùng thư mục mới. Bài Chrome thử năm tab và cuộn qua HTTP. Canvas game dùng 960×540 trong các viewport trình duyệt đã kiểm.

Ca mở khóa Forge dùng cùng classpath sau khi biên dịch ở trên. Replay Desktop bố trí cờ chương và seed, kiểm tiến hóa, chế và gắn ấn, khảm Rune cùng Continue. Chrome dùng bản lưu này để kiểm cường hóa, sửa và tháo Rune qua chuột trong hồ sơ riêng.

```powershell
java --enable-native-access=ALL-UNNAMED -cp "$review;$libs" ReviewControls532 "$review/forge-late" 960 forge-late
python -X utf8 tools/qa/run_web_smoke.py --forge-save "$review/forge-late/qa-platformer.json" --width 960 --output "$review/web-equipped"
```

## Frame nhả Bow/Magic mặt đất

```powershell
$review = 'build/qa/ground-release'
$libs = 'frontend/lwjgl3/build/install/lwjgl3/lib/*'
New-Item -ItemType Directory -Force "$review/out" | Out-Null
javac -encoding UTF-8 -cp $libs -d $review tools/qa/ReviewBench.java tools/qa/R531ReviewCapture.java
java --enable-native-access=ALL-UNNAMED -cp "$review;$libs" R531ReviewCapture 0 1 "$review/out" 960 --ground-release false
```

Hai số đầu chọn lớp 0–3 và họ 1 (Bow) hoặc 2 (Magic). Mỗi lượt kiểm bốn ca gồm đánh thường và tích lực ở hai hướng. Log `GROUND_VFX` ghi vị trí hiệu ứng và điểm phát vật phóng. Ca này kiểm frame và điểm đặt VFX.

## Chương I platformer

Replay LWJGL3 dùng vị trí và trạng thái địch bố trí riêng để kiểm cổng theo nhiệm vụ, hai bẫy, Cai Ngục 40/330 HP sau tử trận, phòng ẩn, ký ức và Continue. Kiểm thêm hai biến thể hợp đồng Hầm Sắt, rút lui, tử trận, thưởng một lần và phím Rune. Replay WebGL dùng bản lưu v5 tạo từ lượt Desktop trong hồ sơ Chrome riêng để kiểm cửa phòng ẩn, bảng hợp đồng, rút lui và Rune Lửa. Chọn thư mục mới cho mỗi lượt.

```powershell
$review = 'build/qa/chapter-one'
$libs = 'frontend/lwjgl3/build/install/lwjgl3/lib/*'
New-Item -ItemType Directory -Force "$review/classes" | Out-Null
javac -encoding UTF-8 -cp $libs -d "$review/classes" tools/qa/ReviewBench.java tools/qa/R531ReviewCapture.java tools/qa/ReviewChapterOne.java
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewChapterOne "$review/desktop"
python -X utf8 tools/qa/run_web_smoke.py --chapter-one-save "$review/desktop/chapter-one.json" --output "$review/web"
```

Để kiểm bằng input ở chỉ số gốc, biên dịch thêm `tools/qa/ReviewOpeningPlay.java` vào cùng classpath. Hai lệnh đi từ Chơi mới qua Cai Ngục đủ 330 HP, hợp đồng và cấp 5 với Rogue Native. Mỗi lượt dùng ô lưu riêng.

```powershell
javac -encoding UTF-8 -cp "$review/classes;$libs" -d "$review/classes" tools/qa/ReviewOpeningPlay.java
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewOpeningPlay hero.rogue "$review/main" 960 0 --chapter
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewOpeningPlay hero.rogue "$review/lore" 960 0 --chapter-lore
```

## Chương II platformer

Dùng save cấp 5 từ một trong hai lượt trên. Desktop tiếp tục save đó rồi bố trí vị trí và HP địch để kiểm cổng, bào tử, trạm dẫn, nhà kính và ký ức. WebGL dùng bản sao trong hồ sơ Chrome riêng để kiểm mở tuyến và Continue ở lối vào rừng.

```powershell
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewChapterOne "$review/forest" "$review/main/route.json"
python -X utf8 tools/qa/run_web_smoke.py --chapter-two-save "$review/main/route.json" --output "$review/forest-web"
```

Replay input dùng save chính thức từ lượt Chương I và đi qua Nhà kính, Grove Sentinel và hợp đồng Rừng Câm. Có thể chạy tiếp bằng save hợp lệ khi vào đấu trường Sentinel nếu cần kiểm riêng từ chốt đó.

```powershell
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewOpeningPlay hero.rogue "$review/forest-play" 960 0 --forest "$review/lore/route.json"
```

## Chương III platformer

Dùng save thật sau khi đã đạt cấp 9. Ca Desktop bố trí vị trí và HP để kiểm bốn cảnh mỏ, van tắt bẫy, chìa dẫn năng lượng, ký ức và thưởng. Các replay điều khiển Chương I–III và Chrome chạy ở chế độ tắt tiếng. Việc nghe âm thanh thực hiện trong lượt kiểm riêng.

```powershell
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewChapterOne "$review/mine" "$review/forest-play/route.json" --mine
python -X utf8 tools/qa/run_web_smoke.py --chapter-three-save "$review/forest-play/route.json" --output "$review/mine-web"
```

Replay ở chỉ số gốc dùng save Trại sau Chương II. Rogue Native sửa súng ở lò rèn bằng input, đi nhánh Trạm làm nguội, hạ Giám quản Lò Nung đủ 700 HP và làm hợp đồng Tro Đỏ đến cấp 13. `route.json` đầu ra dùng để Continue vào Chương IV.

```powershell
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewOpeningPlay hero.rogue "$review/mine-play" 960 0 --mine "$review/forest-play/route.json"
```

## Chương IV platformer

Dùng `route.json` đầu ra từ Chương III. Fixture Desktop kiểm các cổng khóa, vật chứng, cảnh phim thân phận và thưởng ở Trại. Replay `--city` đi tuyến và hai biến thể hợp đồng Kho Lưu Trữ bằng thao tác chơi. Chrome kiểm mở tuyến qua quản thư, Continue và về Trại.

```powershell
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewChapterOne "$review/city" "$review/mine-play/route.json" --city
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewOpeningPlay hero.rogue "$review/city-play" 960 0 --city "$review/mine-play/route.json"
python -X utf8 tools/qa/run_web_smoke.py --chapter-four-save "$review/mine-play/route.json" --output "$review/city-web"
```

## Chương V platformer

Dùng `route.json` đầu ra từ Chương IV. Fixture Desktop kiểm cổng cấp 18, hai biến thể hợp đồng và lựa chọn kết thúc. Số cuối chọn `0` Dập tắt, `1` Khôi phục hoặc `2` Tái sinh. Dùng thư mục riêng cho mỗi lựa chọn. Replay `--final-forge` đến Tái sinh qua lượt chơi Rogue Native, hạ Người Gác đủ 1.050 HP. Bài Web dùng `before-ending.json` từ fixture Desktop để kiểm điều kiện, xác nhận và Continue.

```powershell
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewChapterOne "$review/forge-rebirth" "$review/city-play/route.json" --forge 2
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewOpeningPlay hero.rogue "$review/forge-play" 960 0 --final-forge "$review/city-play/route.json"
python -X utf8 tools/qa/run_web_smoke.py --ending-save "$review/forge-rebirth/before-ending.json" --output "$review/ending-web"
```

Replay từng lớp dùng đúng save do lượt trước tạo. Có thể dùng save tử trận để kiểm Continue về Trại, giữ EXP và chạy lại tuyến. Replay mua bình, sửa vũ khí và khảm Rune Đất đã nhặt bằng giao diện trong game. Khi bật `--final-forge`, truyền thêm `0`, `1` hoặc `2` sau đường dẫn save để chọn Dập tắt, Khôi phục hoặc Tái sinh. Mặc định là Tái sinh.

## Nhiệm vụ cá nhân

Dùng `route.json` tại Trại từ lượt `--final-forge`. Fixture Desktop kiểm cả ba nhiệm vụ và hậu truyện. Chrome dùng bản sao trong hồ sơ riêng để trả nhiệm vụ Lời Thề Của Người Gác bằng input và đọc lại save.

```powershell
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewChapterOne "$review/companions" "$review/forge-play/route.json" --companions
python -X utf8 tools/qa/run_web_smoke.py --companions-save "$review/forge-play/route.json" --output "$review/companions-web"
```

## Đường chạy mặc định

Sau khi build Desktop và Web, chạy bootstrap phát hành với ô lưu QA riêng. Có thể bỏ tham số thứ hai để kiểm Chơi mới. Khi truyền tệp R5, replay kiểm chuyển đổi, sau đó tạo slot platformer lỗi trong thư mục QA để kiểm từ chối an toàn. Chrome mở trang standalone `index.html`.

```powershell
javac -encoding UTF-8 -cp "$review/classes;$libs" -d "$review/classes" tools/qa/ReviewProduction.java
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewProduction "$review/default-new"
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewProduction "$review/default-migrate" "$review/legacy-campaign.json"
python -X utf8 tools/qa/run_web_smoke.py --production --output "$review/default-web"
python -X utf8 tools/qa/run_web_smoke.py --production-legacy "$review/legacy-campaign.json" --output "$review/default-web-migrate"
```

Fixture Chương IV cũng kiểm thẻ tải, nhấn giữ Enter qua lúc đổi cảnh và ghé lại sau khi đã lưu. Log `ChapterLoad` đo từ thao tác mở tuyến đến frame phòng nhận input. Trang `dev.html` ghi phép đo chương trong console.

## Âm thanh chiến dịch

Fixture Desktop mở Trại, Hầm và mỗi chương qua bộ nạp cảnh với OpenAL bật. Bài kiểm xác nhận cả nhạc và âm nền, giữ track khi đổi phòng cùng chương, chuyển âm lượng, giải phóng track cũ và phát SFX. Smoke Chrome `--production` và `--production-legacy` xác nhận trình duyệt đã phát hai track của cảnh sau Tiếp tục. Chrome chạy tắt tiếng ở cấp trình duyệt.

```powershell
$review = 'build/qa/campaign-audio'
$libs = 'frontend/lwjgl3/build/install/lwjgl3/lib/*'
New-Item -ItemType Directory -Force "$review/classes" | Out-Null
javac -encoding UTF-8 -cp $libs -d "$review/classes" tools/qa/ReviewBench.java tools/qa/R531ReviewCapture.java tools/qa/ReviewCampaignAudio.java
java --enable-native-access=ALL-UNNAMED -cp "$review/classes;$libs" ReviewCampaignAudio "$review/desktop"
```

## WebGL

Máy chủ HTTP cục bộ phục vụ `frontend/html/build/standalone` cùng `dev.html` cho Developer Mode. Mở Chrome với hồ sơ kiểm thử riêng, `--window-size=960,540` và `--remote-debugging-port=19491`. Chạy bằng Node có WebSocket tích hợp và Python có Pillow.

```powershell
python -X utf8 tools/qa/serve_r531_web.py 19490
node tools/qa/check_r531_web.cjs build/qa/r531/web http://127.0.0.1:19490/dev.html 19491 r532
```

## Gói nghiệm thu

```powershell
python -X utf8 tools/qa/package_review.py verify-archive 'D:/project/IRONBOUND_ARCHIVE/qa-history/IRONBOUND_R531_QA_REVIEW.zip'
```

Lệnh trên đọc ZIP R5.3.1 đã bàn giao, kiểm tra CRC, giải nén thử và giải mã toàn bộ video. Dùng `IRONBOUND_QA_FFMPEG` hoặc FFmpeg trong `PATH` nếu máy chưa có FFmpeg trong cây công cụ QA cục bộ. Các chế độ `assemble`, `verify` và `refresh` tạo lại hồ sơ lịch sử, dùng dữ liệu đầu vào ở `build/r531-qa/`, `build/r53-visual/` và replay trong `build/handoff/r531-review-work/raw/`. ZIP tạo lại nằm trong `build/qa/r531/` theo mặc định. Có thể dùng `IRONBOUND_QA_WORK` và `IRONBOUND_QA_OUTPUT` để chọn nơi làm việc và lưu ZIP tạo lại.
