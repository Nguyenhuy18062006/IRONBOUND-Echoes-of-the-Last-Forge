# Kiểm thử IRONBOUND R5.3.1

## Tài nguyên và đường chạy

- ZIP R5.3 RC1 `e490d51339a088ff7b570110f48d71eaf68f05461c8fae943b3f657f7f3a7319`. ZIP R5.3.1 `555567509e47f7aadf7ccc14bd03dae83397bd43833bd426d8dd72d2b52969af`. Cả hai khớp kích thước và checksum bàn giao.
- `stage.cjs` tạo tám tệp ghép riêng. Sáu trang PNG đổi phần dash, khớp pixel nửa chứa combo ở cả màu lẫn material. Diff JSON giới hạn trong tám frame và socket của mỗi atlas đổi cùng bốn marker `dash_ground.suggestedVfx` thành `null`. Rogue giữ nguyên atlas. Verifier đếm **688 frame, 74 clip, 4.064 socket, 0 frame trống hoặc trùng**.
- `check-base.cjs` khớp 12 tổ hợp lớp/vũ khí. Hồi quy Java qua 28 marker combo, 16 đòn địch ứng viên, bảy binding dự phòng cùng các ca vật lý, combat, tài nguyên, XP và rèn.
- `tools/check_runtime_assets.py` kiểm cả payload và alias preloader Web. App-image, `installDist` và Web standalone dùng 294 tệp runtime được lọc, gồm giấy phép font. `characters/smith-motion.png` thuộc `DeveloperRoom` F2 và chỉ xuất hiện trong cây nguồn và đầu ra shell thử nghiệm riêng. Manifest Web dùng LF để GWT đọc cờ tải trước trên Windows.

## Dash và tiếp xúc sàn

| Đo ở mô phỏng 120 Hz | A · Giảm tốc tuyến tính | B · Bùng đầu, giảm dần bậc hai |
| --- | ---: | ---: |
| Vận tốc trung bình tick đầu | 1.360,4 px/s | 2.198,0 px/s |
| Quãng đường ở 50 / 100 / 150 ms | 64,38 / 120,00 / 166,87 px | 92,27 / 149,37 / 183,05 px |
| Quãng đường ở 200 ms | 205,00 px | 205,00 px |
| Chi phí và miễn nhiễm | 20 thể lực, 19 tick miễn nhiễm | 20 thể lực, 19 tick miễn nhiễm |

Hai đường cong qua ca vách mỏng, chặn lướt trên không lần hai và khôi phục lượt khi tiếp đất. Replay 30/60/120/144 Hz dùng chung input theo tick và khớp vị trí, camera, thể lực trong 480 tick. Ca Desktop qua 16 cấu hình cho mỗi lớp ở Trại, gồm hai hướng, ground/air, A/B và VFX on/off. Log ghi đủ atlas frame 0–7 của từng lớp theo cả hai hướng ở ground dash. Mỗi đoạn có 52 frame liên tiếp và log tọa độ. Video 0,25× giữ nguyên frame, phát chúng ở 15 FPS thay cho 60 FPS.

Đá và kim loại cho 0 hạt khi chạy thường ở ca mô phỏng. Replay xác nhận 0 hạt trong pha chạy thường trên nền đá của cả bốn lớp. Dirt/sand và water dùng contact slot trong clip walk/run và hạt có thời lượng hữu hạn. Lượt nhảy thử đo tốc độ tiếp đất 624,6 px/s trước khi bộ vật lý đưa vận tốc về 0. Hai phòng thử dùng sàn đá và bục kim loại, còn bụi đất và giọt nước được kiểm bằng fixture vật liệu.

## Idle, combat và shader

- 12 tổ hợp idle được quay riêng 480 frame ở trạng thái thường. QA dùng fixture hạ thể lực rồi để game hồi tự nhiên. Ca cảnh giác đi từ Trại vào Hầm và tiếp cận địch bằng input. Cả bốn lớp qua đủ bốn slot trong mỗi họ vũ khí, giữ tọa độ chân và chuyển nhịp khi hồi thể lực.
- Trước bản vá, Desktop qua 12 tổ hợp ở bài đòn mở đầu, combo ba nhịp, dash và quay lại đúng địch bị thương. Chín địch qua đòn mở ở HP chuẩn. Ca R5.3.1 tắt VFX ghi chuỗi nhảy, dash, combo, tích lực và cả tám kỹ năng native. Riposte dùng input parry với fixture đặt chuột sống cách người chơi 30 px. Cả hai kỹ năng súng có nạp đạn trước khi thử.
- Hồi quy chiến dịch R5 qua nhánh Chapter I–V, ba kết thúc, Forge, túi, kho, journal, map và Continue với HP/XP có kiểm soát. Ảnh `forge.png` cho thấy bảng công thức và mô tả hai cột của luồng hiện hành. Concept duyệt còn có bảng trang bị cạnh nhân vật và lưới vật phẩm. Luồng này dùng renderer chiến dịch R5.
- `F2` đổi Lite/Lit/Off. `Alt+F2` tắt hiệu ứng chuyển động, combat, không khí, ánh sáng thêm và rung để soi pose. Đạn, bẫy và cảnh báo sát thương vẫn được vẽ vì mang thông tin gameplay. `Alt+F8` chọn A/B cho lần dash kế.

## Bằng chứng

- `build/r531-qa/dash/AB-1x.mp4` và `AB-025x.mp4` đặt hai đường cong cạnh nhau. `R53-R531-1x.mp4` và `R53-R531-025x.mp4` đối chiếu hai gói art bằng đường cong A. Các đoạn từ `build/r53-visual/motion-review/` là baseline game R5.3 trước bản vá.
- `build/r531-qa/idle/` có video ba họ vũ khí, nhịp kiệt sức và nhịp cảnh giác của từng lớp. `IDLE_CASE` và `IDLE_COMBAT` trong log là số thứ tự frame đầu mỗi chương.
- `build/r531-qa/transitions/`, `build/r531-qa/combat/`, `build/r531-qa/web/` và `build/r531-qa/asset-audit/` chứa các đoạn VFX Off, capture game, log WebGL và kết quả đối chiếu atlas.
- Chrome WebGL qua menu, F3, ba chế độ ánh sáng, nhảy, lướt, chạy và Esc. `build/r531-qa/web/result.log` ghi kết quả. Ảnh `lit.png`, `off.png` và `room.png` lấy từ chính canvas đang chạy.
- `windows-final.jfr` ghi các frame `PlatformerView.render` từ EXE ở thư mục phát hành. `core.jar` trong app-image khớp `6AE194A2B4A77DEF2FA2E5710E53C942ADAFB6A1858C1FEBA5C796E1E26FC8DB` ở thư mục stage.

## Clone sạch và chi phí render

Clone cục bộ từ `3b45f342aced8e65c45069cf44b7bc7695f9d102` qua cả 18 task của `:core:r521Regression :lwjgl3:installDist :lwjgl3:stagePlatformerPreview :html:standalone`. Payload Desktop/Web qua verifier 294 tệp. Menu, chọn lớp, chuyển Trại và Hầm đã chạy bằng JAR lấy từ clone. Chrome chạy lại cả lượt input WebGL trên bản build này. Xem `build/r531-qa/clean-build.log`, `clean-desktop.log` và `web/clean/result.log`.

Các số đo dưới đây thu trong 534 frame của cùng replay Smith ở 960×540 trên RTX 4060 Laptop. Stopwatch đo phía CPU quanh `GearsmithGame.render`, gồm các khung cần tải tài nguyên. Cột draw call lấy từ `SpriteBatch`; heap là snapshot cuối replay.

| Ánh sáng | p50 (ms) | p95 (ms) | p99 (ms) | Sprite draw calls/frame | Heap (MiB) |
| --- | ---: | ---: | ---: | ---: | ---: |
| Off | 0,255 | 0,601 | 26,493 | 37,18 | 42,51 |
| Lite | 0,268 | 0,663 | 24,372 | 37,18 | 36,02 |
| Lit | 0,264 | 0,691 | 25,155 | 37,18 | 55,88 |

Mốc p99 còn vượt 16,67 ms ở cả ba chế độ. Cần đo thời gian trình chiếu và tải GPU, lượt đổi texture, GC, tải tài nguyên và giao chiến đông địch trước khi chốt hiệu năng. Kiểm thử còn chờ nghiệm thu tính tự nhiên từng tư thế, cửa sổ parry và recovery, đủ phase boss, cân bằng năm chương, ba kết thúc và save/Continue của chiến dịch platformer.
