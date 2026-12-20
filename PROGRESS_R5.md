# Tiến độ IRONBOUND R5.1.0

Nhánh `r5/campaign` tiếp tục từ `a132d2a` (`feat: separate player launch from developer mode`). Hai thay đổi có sẵn trong `tools/R4Smoke.java` và `tools/import_r4.py` được giữ trong cây làm việc.

| Giai đoạn | Trạng thái |
| --- | --- |
| 1. Audit và kiểm tra bộ bàn giao | Đã xác minh ZIP, các bản dữ liệu cùng tên, build nền và smoke test R4. |
| 2. Tài nguyên, renderer, viewport và camera | Đã nối menu, Trại Tro Tàn và lối vào Hầm ngục với atlas R5. Áp dụng pivot, lật theo hướng gốc, sắp xếp theo chân, bóng tiếp xúc và lớp foreground/atmosphere riêng. Các scene còn lại cần nối khi mở chiến dịch. |
| 3. Menu, thiết lập, cinematic, chọn lớp và tutorial | Menu có logo, khung đồng và skin tương tác riêng. Đã nối thiết lập lưu cục bộ, pause và xác nhận thoát. Chờ luồng cinematic, chọn lớp và tutorial. |
| 4. Trại, NPC, tương tác, nhiệm vụ | R4 có nhận nhiệm vụ đầu và mở cổng. Cần triển khai mục tiêu, thưởng, nhật ký, kho, tiệm và tương tác còn lại. |
| 5. Combat, lớp, vũ khí và boss | R4 có combat Smith và chuột ở lối vào. Cần bốn lớp, sáu họ, tám kỹ năng và chín loại địch. |
| 6. RPG, rèn, độ bền và tử trận | R4 có bảng EXP và cấp 1–20. Cần 77 vật phẩm, 31 công thức, hiệu ứng ẩn, gear chung, sửa đồ, bảo hộ và tử trận. |
| 7. Chương I và save/load | Cần nối đủ năm scene đầu, boss, checkpoint, save phiên bản và xác nhận ghi đè. |
| 8. Chương II–V | Cần nối 14 scene còn lại, chapter gates, nhiệm vụ tùy chọn và bounty. |
| 9. Cinematic, ending và credits | Cần tích hợp đủ bảy sequence, 11 still, ba ending, epilogue và hậu truyện. |
| 10. Kiểm thử tổng thể và phân phối Windows | Cần build hai nền tảng, kiểm tra render/chơi, gắn icon và kiểm tra bản phân phối Windows. |

## Gói nguồn và đối chiếu

- `drive-download-20261220T102725Z-1-001.zip` có đủ bốn PART, DOCS_UPDATE_01 và PART_INDEX. Kích thước, số mục và SHA-256 của bốn PART khớp chỉ mục.
- Giải nén vào `frontend/art-source/release-r5/IRONBOUND_R5_1_0_HANDOFF`, áp dụng DOCS_UPDATE_01 sau cùng. Kết quả là 285 tệp. Thư mục nguồn nằm ngoài danh sách tệp Git và ngoài thư mục runtime.
- Chạy `python -X utf8 frontend/art-source/release-r5/IRONBOUND_R5_1_0_HANDOFF/tools/verify_r5.py`. Bật UTF-8 để sửa lỗi đọc JSON tiếng Việt bằng bảng mã mặc định Windows. Verifier qua 284 SHA-256, 65 texture, 943 tham chiếu frame/cell, 19 scene, 77 item, 11 still và 45 audio.
- Đối chiếu từng byte các JSON MVP, Ch.II–V, cinematic và progression, cùng DOCX canon và Item Progression Codex có bản tương ứng trong repo R4. Tất cả đều khớp.
- Còn QA semantic trên 128 frame thủ cung/phép được đánh dấu. Nền là composite. Gói có foreground và atmosphere riêng. Cần kiểm tra alpha, pivot, chuyển động và phối âm trong game. Chưa phát hiện thất lạc tệp trong gói.

## Chuẩn hình ảnh do chủ dự án duyệt

| Concept | Dùng khi nghiệm thu |
| --- | --- |
| `Ironbound foundry boss battle and forge UI.png` | Khung chân dung và thanh HP/thể lực/EXP, cảnh báo đòn nằm trên sàn, nhịp hiệu ứng khi trúng, panel đồng và bố cục inventory/forge. Chỉ số, tên và phím trong hình là minh họa. |
| `Ironbound Heroes at the Ashen Forge.png` | Chiều sâu dọc sàn, nhân vật cân đối và cùng tỉ lệ với NPC, lớp đạo cụ tiền cảnh, đèn cam và nền xanh. Cảnh chơi chỉ có một hero điều khiển. |
| `Ironbound Forge Title Screen.png` | Nền lò rèn, logo góc trái, nút xếp dọc, màu tập trung hổ phách, viền đồng mảnh có họa tiết bốn góc. Dùng chung ngôn ngữ khung này trên các màn hình tiếp theo. |

- Dựng từng lớp bằng tài nguyên có ID trong R5, giữ concept ở vai trò đối chiếu. Menu dùng nền sạch, logo, viền và ba skin nút từ atlas. Chuột hover/nhấn và bàn phím dùng trạng thái thực. Chữ giao diện dùng font bitmap tiếng Việt hiện có, kiểu sans khác serif ở concept.
- Nền Trại R5 chứa lò rèn, sạp và cổng mở trong tranh. Dùng lớp nền cho hình tĩnh ở đúng khu vực đó để tránh nhân đôi hình. Độ lớn và phối cảnh cổng đóng còn cần đối chiếu khi nghiệm thu bản đồ. Tọa độ tương tác và footbox giữ theo dữ liệu logic.
- HUD hiện có chân dung Smith, HP/thể lực/EXP thực và nhiệm vụ có khung đồng. Thanh boss, thanh phím kỹ năng, inventory và forge chờ gameplay tương ứng.

## Kiểm tra đã chạy

- Build nền R4 bằng JDK 26.0.1, Gradle 9.4.1 và cache `.gradle/tool-home`. `:html:standalone` và `:lwjgl3:installDist` thành công. Gradle `test` báo `NO-SOURCE`; các ca thực tế nằm trong `tools/CombatSmoke.java` và `tools/R4Smoke.java`.
- Baseline R4 qua mô phỏng đòn búa, EXP, ba đợt F2 và smoke LWJGL3 người chơi/Developer Mode. Lượt R5 đầu tiên qua smoke LWJGL3 (render, di chuyển, va chạm, nhận nhiệm vụ, chuyển cảnh, đánh chuột và EXP). Có ảnh menu/trại/hầm trong `build/r5-check/desktop-720p` ở 1366×768.
- Chrome/WebGL đã chạy menu R5 và luồng Trại → NPC → Hầm → quay về → đánh, có ảnh chụp vào `build/r5-check/web`. Lần đầu RPC `Runtime.enable` hết hạn. Lần chạy Chrome bằng hồ sơ kiểm thử riêng và `--no-sandbox` đi qua luồng bàn phím.
- `tools/R5UiSmoke.java` qua menu, kiểm tra Continue khi chưa có save, âm lượng được lưu độc lập theo kênh, khóa di chuyển khi pause, tiếp tục và hủy xác nhận thoát ở 960×540, 1280×720 và 1920×1080. Ảnh chụp trong `build/r5-check/desktop-960`, `desktop-1280` và `desktop-1920`. Mix âm thanh, fullscreen, alpha/pivot qua cả chuỗi animation, phối cảnh cổng, boss, inventory/forge, 128 frame thủ cung/phép và toàn bộ chiến dịch còn chờ kiểm tra.

```powershell
$env:GRADLE_USER_HOME = (Resolve-Path .gradle/tool-home).Path
python -X utf8 tools/import_r5.py
.\gradlew.bat --offline :lwjgl3:installDist :html:standalone
$lib = (Resolve-Path frontend/lwjgl3/build/install/lwjgl3/lib).Path
$classes = (New-Item -ItemType Directory -Force build/r5-check/classes).FullName
$tmp = (New-Item -ItemType Directory -Force build/r5-check/tmp).FullName
javac --release 8 -encoding UTF-8 -cp "$lib/*" -d $classes tools/R5UiSmoke.java tools/CombatSmoke.java
java -cp "$lib/*;$classes" gearsmith.game.CombatSmoke
java --enable-native-access=ALL-UNNAMED "-Djava.io.tmpdir=$tmp" "-Dorg.lwjgl.system.SharedLibraryExtractPath=$tmp" -cp "$lib/*;$classes" R5UiSmoke 1920 build/r5-check/desktop-1920
```
