# Checkpoint IRONBOUND R5.3.2

Phạm vi phát hành gồm gameplay và đồ họa của bốn lớp, 19 cảnh và năm chương, kiểm thử, cân bằng và đóng gói Windows/Web. Android, iOS, tài khoản, cloud save và co-op thuộc kế hoạch sau phát hành. Nhánh làm việc `r521/architecture-refactor` giữ riêng hai sửa đổi cục bộ ở `tools/R4Smoke.java` và `tools/import_r4.py`.

## Đã xác minh

| Hạng mục | Bằng chứng |
| --- | --- |
| Dash B | Commit `eecfe6e`. B mặc định, profile sống trong `PlatformMotion`, F5/F6/F7 và chuyển phòng bảo toàn lựa chọn. Ca đỏ trên bản cũ đi 64,375 px ở tick 6 dù ghi B. Bản mới đi 92,265625 px ở tick 6 và 205 px ở tick 24. |
| Ma trận dash | 96/96 B và 96/96 A với bốn lớp, Native/Bow/Magic, đất/không, trái/phải và VFX bật/tắt. Đối chiếu F4–F6 Native ở hai hướng, CRC và video tại `build/handoff/IRONBOUND_R531_DASH_B_CHECKPOINT.zip`, SHA-256 `0742a6beae672e10bcec4c496bcf3bf3125b5e5201466ac66ce1d781d0ace48b`. |
| Input cuối dash | Hồi quy tái hiện mất tap ở tick 20. Bộ đệm nhận tap trong 125 ms cuối và phát đòn thường sau khi dash kết thúc. Tap sớm ở tick 2 hết hạn. Ca mô phỏng kiểm đủ bốn lớp. |
| Idle R5.3.2 | Commit nhập asset `7d63f2d`. ZIP nguồn SHA-256 `bc408cbcd5b253a5c4be46c4305d829ebc3912983c6e6f5fcf93fa3f6fae23ae`. Xác minh 24 trang, 480 frame, 36 clip và chân cố định trong từng loop. Lần import lại báo 0 tệp thay đổi. Các phần `sync`, dash, combo và asset shader cũ giữ nguyên dữ liệu. |
| Idle Desktop | `ReviewIdle532` kiểm 216 điều kiện runtime, kiểm đúng mode, binding, khung, tọa độ chân, hướng, và tối thiểu ba vòng mỗi ca. Các video LITE có hai hướng theo từng tổ hợp. Các chế độ OFF/LIT có log kiểm đủ khung. Điều kiện cảnh giác và kiệt sức được giữ chủ động bằng fixture. `build/handoff/IRONBOUND_R532_IDLE_QA.zip` có 12 video 30 FPS, CSV và ảnh từ runtime. CRC và giải mã đã qua, SHA-256 `99739b61777d0d46ab19581a1af780526cc0b04c1f4424ffc0ff031bd9e682f5`. |
| Combat liên tục | Replay mới ở Hầm dùng quái và HP chuẩn, giữ phòng qua startup, tác động và recovery. Log có mẫu mỗi tick, phát đạn và HP mục tiêu. 9/12 ca kích hoạt cả ba nhịp. Rogue Native, Rogue Magic và Gadgeteer Magic chưa kích hoạt đủ ba nhịp trong lượt đó. Ba nhịp kích hoạt chưa chứng minh từng nhịp trúng. |
| Combat bổ sung | Hồi quy `comboHits` qua 36 lần trúng theo 12 tổ hợp trên mục tiêu đứng thử 500 HP và qua ca đánh hụt ngoài tầm. `build/qa/r532/combo-hit-matrix.log` ghi damage quan sát. Replay Native với Clockwork Guard 74 HP chuẩn qua đủ ba nhịp ở Runebound và Rogue. Smith và Gadgeteer dừng ở hai nhịp. |
| Mốc video | Smith Native trước đây ghi 9.333 ms theo frame nguồn. `rawFrame=560`, `trimStartFrame=506`, `clipFrame=54`, `clipTimeMs=900` ở 1×. Công cụ giữ các cột riêng, clip chậm lịch sử dừng trước F3. |
| Điều khiển R5.3.2 | Commit runtime `56a5c5a`. Bộ action dùng chung remap bàn phím/chuột. Chuột trái phân loại tap trên lúc nhả và giữ từ 160 ms, chuột phải đỡ. Kiểm Desktop qua tap, tích lực, guard, xung đột phím, Hủy, Áp dụng, đọc lại Preferences và khóa combat khi Pause ở 960×540, 1280×720, 1920×1080. |
| Settings và Developer | Settings vào từ Pause và Main Menu. Đã nối các bus âm thanh, màn hình/FPS/VSync, ánh sáng, VFX, rung, chớp, gợi ý và tỉ lệ HUD. Web báo tùy chọn hiển thị do trình duyệt quản lý. F8 mở menu Developer riêng, bản QA Windows chạy `--platformer-preview` với Developer tắt. |
| Build và đóng gói | `:core:r521Regression :lwjgl3:installDist :lwjgl3:stagePlatformerPreview :html:standalone` thành công. Verifier qua 318 tệp ở Desktop, app-image và Web. EXE QA `build/qa/r532/windows/IRONBOUND-R53/IRONBOUND-R53.exe` chạy JVM và vòng LWJGL3. |
| WebGL | `build/qa/r532/web-final/result.log` qua Developer F8, Dash, Pause, Settings. Log HTTP xác nhận menu chưa tải trang idle. Sau khi vào game, LITE yêu cầu sprite của Smith, LIT yêu cầu thêm material tương ứng. |

Ma trận và log raw nằm trong `build/qa/r531/dash-b-check-*`, `build/qa/r531/continuous-ticks-*` và `build/qa/r532/idle-*`. Runebound dùng thư mục `idle-runebound-*` ở lần chạy lại do lần đầu tranh quyền giải nén `lwjgl.dll` giữa các tiến trình. `tools/qa` chứa công cụ tạo replay và ZIP. ZIP bàn giao R5.3.1 cũ vẫn giữ nguyên.

## Dọn ngay trong quá trình phát triển

Kiểm kê đợt này ghi **11.006.595.519 byte** trước và **10.969.019.608 byte** sau. Xóa **37.575.911 byte** từ ZIP Dash B nháp sau khi so từng mục với checkpoint cuối. Chỉ hai ảnh Web bị cắt khung đã được thay bằng ảnh đầy đủ. Ổ D tăng **37.576.704 byte** tại thời điểm đo. Các ZIP nguồn còn lại cần bản gốc Google Drive khớp phiên bản và checksum trước khi xóa. Tìm kiếm Drive hiện chưa trả bản ZIP trùng. ZIP R5.3.2 ở Downloads nên không nằm trong phạm vi dọn GamePixel.

Lượt dọn QA sau đó đo **12.462.748.450 byte** trước và **11.491.722.422 byte** sau. Đã bỏ app-image thử mang phiên bản cũ trong `build/qa/r532/windows-stale` và hai hồ sơ Chrome tạm `web-smoke/profile-local`, `web-final/profile-local`. Dữ liệu đo, ảnh, EXE R5.3.2 mới và ZIP bằng chứng vẫn còn. Hai lượt loại bỏ tổng cộng **1.008.601.939 byte** tệp, chưa tính phần đầu ra mới phát sinh giữa hai lượt. Sổ chi tiết ở `build/qa/r532/cleanup-zip-r532.json` và `cleanup-r532-qa.json`.

Lượt thứ ba đo **11.579.351.432 → 11.290.199.992 byte**. Đã dọn 16 video thăm dò có clip và trace đầy đủ thay thế. Tổng ba lượt thu hồi **1.297.753.379 byte** tệp. Danh sách 10 ZIP cùng SHA-256 nằm tại `build/qa/r532/zip-inventory.csv`. Snapshot không có hai ZIP trùng byte hoặc nhóm tệp trùng byte trong `frontend/assets`. `storage-audit.json` ghi các thư mục lớn và từng video đã dọn.

Với các gói tiếp theo, lưu checksum, nhập payload thực dùng, ghép JSON có kiểm tra trùng khóa, xác minh tham chiếu động và payload Desktop/Web. Xóa bản local đã tích hợp khi xác minh được bản gốc trên Drive. Giữ nguồn duy nhất, tài liệu, save và QA đang dùng cho nghiệm thu.

## Cổng 19 cảnh · NO-GO

Các lượt replay idle nói trên xác minh vòng lặp có điều kiện cố định. Còn phải duyệt đầy đủ chuyển mode, chuyển từ idle sang chạy và đánh, cùng tỉ lệ vũ khí ở OFF/LIT. Bản hai phòng và chiến dịch hiện hành vẫn có luồng riêng. Tutorial chiến dịch đã đọc phím động và có lệnh xem lại trong Settings. Chuỗi bài phân tầng đầy đủ, màn túi đồ/bản đồ trong bản platformer và kiểm Save/Continue, mất focus, hồi sinh chuẩn trên bốn lớp vẫn còn mở. Các tùy chọn HUD phụ và số sát thương cần hoàn thiện, đối chiếu tiếp theo checklist người dùng.

Combat còn thiếu xác nhận damage chính xác cho từng nhịp và từng projectile, bài Magic trên không 4/4, parry/counter/hurt/hồi sinh trên đủ tổ hợp, tám kỹ năng với điều kiện tác động, boss đủ phase ở HP chuẩn, và hiệu năng dưới tải VFX thật. Chỉ chuyển sang 19 cảnh, năm chương khi các cổng có bằng chứng đạt. Bản Windows và Web phát hành chính thức thuộc bước sau nghiệm thu và cân bằng.

## Checkpoint sau cleanup và replay ba combo

- [Báo cáo cleanup](CLEANUP_R532.md) ghi số byte ròng, tệp đã xóa và build Desktop/Web. EXE QA hiện hành nằm tại `build/windows-release/IRONBOUND-R53/IRONBOUND-R53.exe`.
- Ba tổ hợp còn thiếu đều qua replay chuột trái thật từ lớp input ở Hầm. Clockwork Guard bắt đầu **74 HP**. Rogue Native ghi **74 → 60 → 46 → 32**. Rogue Magic và Gadgeteer Magic đều ghi **74 → 64 → 54 → 44**. Ba nhịp bắt đầu theo thứ tự 1, 2, 3 và mỗi đợt giảm HP đến sau lần phát tương ứng, trước lần phát kế tiếp. Bài Magic mở ở khoảng 160 px, trong tầm của đòn và ngoài cự ly cận chiến.
- [Mốc theo tick và theo clip](../build/qa/r532/combo-acceptance/combo-timeline.csv) · [Rogue Native 1×](../build/qa/r532/combo-acceptance/rogue-native-1x.mp4) · [Rogue Native 0,25×](../build/qa/r532/combo-acceptance/rogue-native-0p25x.mp4) · [Rogue Magic 1×](../build/qa/r532/combo-acceptance/rogue-magic-1x.mp4) · [Rogue Magic 0,25×](../build/qa/r532/combo-acceptance/rogue-magic-0p25x.mp4) · [Gadgeteer Magic 1×](../build/qa/r532/combo-acceptance/gadgeteer-magic-1x.mp4) · [Gadgeteer Magic 0,25×](../build/qa/r532/combo-acceptance/gadgeteer-magic-0p25x.mp4).
- Các lượt với Archive Warden 180 HP đi được tới combo 2 và bị ngắt. Trace lưu riêng ở `build/qa/r531/r532-closeout-*`. Ca Clockwork Guard xác minh nối đủ chuỗi và từng đợt phát trúng ở một điều kiện cụ thể. Đòn của Rogue Native bắn hai viên mỗi lần phát. Trace hiện ghi HP thay đổi theo đợt phát. Chứng cứ theo từng viên trong tình huống nhiều projectile cùng chạm địch vẫn cần đo riêng.
- Desktop kiểm lại tap, hold, guard, remap, Pause và Developer F8 tại 960×540, 1280×720 và 1920×1080. Chrome WebGL kiểm lại Dash B, LITE/LIT, Pause, Settings và menu F8 sau build.

- HUD ở phòng thử dùng phím đang gán cho tương tác, leo thang, chiến đấu và nạp đạn. Gợi ý thang dùng cùng kiểm tra va chạm với thao tác leo thang. Desktop và Web build lại thành công, EXE kiểm vòng render và replay Rogue Native giữ đủ ba nhịp. [HUD leo thang](../build/qa/r531/r532-hud-ladder-and-combo/ladder.png) · [Build](../build/cleanup-r532-final/hud-build.log) · [WebGL](../build/cleanup-r532-final/web-hud-verified/result.log)

Cổng 19 cảnh tiếp tục chờ duyệt chuyển động bốn lớp và kiểm đầy đủ kỹ năng, phòng thủ, boss ở HP chuẩn, Save/Continue và hồi sinh. Boss Guardian ở bài thử hiện có mốc fixture HP thấp, vì vậy cần replay full HP trước khi chốt qua cổng. Git HEAD khi bắt đầu checkpoint là `d8e8836`. Các lần sửa workspace trước đó vẫn nằm nguyên trong cây làm việc.
