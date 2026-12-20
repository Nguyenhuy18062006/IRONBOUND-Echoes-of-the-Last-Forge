# Tiến độ IRONBOUND R5.1.0

Nhánh `r5/campaign` tiếp tục từ `a132d2a` (`feat: separate player launch from developer mode`). Hai thay đổi có sẵn trong `tools/R4Smoke.java` và `tools/import_r4.py` được giữ trong cây làm việc.

Mốc tài nguyên, HUD và cài đặt đã commit ở `9cf68d2`.

| Giai đoạn | Trạng thái |
| --- | --- |
| 1. Audit và kiểm tra bộ bàn giao | Đã xác minh ZIP, các bản dữ liệu cùng tên, build nền và smoke test R4. |
| 2. Tài nguyên, renderer, viewport và camera | Đã nối menu và năm scene đầu với atlas R5. Áp dụng pivot, lật theo hướng gốc, sắp xếp theo chân, bóng tiếp xúc, nền composite và lớp foreground/atmosphere riêng. |
| 3. Menu, thiết lập, cinematic, chọn lớp và tutorial | Có menu, âm lượng theo kênh, thiết lập lưu cục bộ, pause, xác nhận thoát, cinematic mở đầu/thức tỉnh và màn chọn bốn lớp. Tutorial đầu đã theo dõi di chuyển, né, tương tác, đòn trúng và bỏ qua. Còn khu tập an toàn, các bước túi đồ/rèn và xử lý bài hướng dẫn đầy đủ. |
| 4. Trại, NPC, tương tác, nhiệm vụ | Đã nối nhiệm vụ Trại và mục tiêu Ch.I, cổng, cần gạt, chìa khóa và vật chứng. Cần nhật ký đầy đủ, lò rèn, kho, shop, các NPC và nhiệm vụ còn lại. |
| 5. Combat, lớp, vũ khí và boss | Bốn lớp vào gameplay với sprite, chỉ số và vũ khí gốc. Có đạn bay, bình văng vùng, băng đạn/nạp, đỡ, parry và tích lực. Chuột, lính cơ khí và Cai ngục có vùng cảnh báo theo dữ liệu. Cần tinh chỉnh đòn phụ từng họ, thêm cung/phép, tám kỹ năng và sáu địch còn lại. |
| 6. RPG, rèn, độ bền và tử trận | Có EXP/cấp, ví đầu và trừ xu một lần khi tử trận. Cần 77 vật phẩm, 31 công thức, hiệu ứng ẩn, gear chung, sửa đồ, bảo hộ và bounty. |
| 7. Chương I và save/load | Có đường chơi Trại → lối vào → hành lang → boss → ký ức → Trại, phòng bí mật tùy chọn, autosave phiên bản, Continue, xác nhận ghi đè và hồi sinh tại checkpoint. Còn bẫy động, rương cứu trợ, cấp ấn rèn, đối thoại và nghiệm thu cân bằng Ch.I. |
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
- HUD dùng chân dung lớp đang chơi, HP/thể lực/EXP thực, đạn Rogue và nhiệm vụ có khung đồng. Có thanh HP Cai ngục. Thanh kỹ năng, inventory và forge chờ hệ thống tương ứng.

## Kiểm tra đã chạy

- Build nền R4 bằng JDK 26.0.1, Gradle 9.4.1 và cache `.gradle/tool-home`. `:html:standalone` và `:lwjgl3:installDist` thành công. Gradle `test` báo `NO-SOURCE`; các ca thực tế nằm trong `tools/CombatSmoke.java` và `tools/R4Smoke.java`.
- Baseline R4 qua mô phỏng đòn búa, EXP, ba đợt F2 và smoke LWJGL3 người chơi/Developer Mode. Lượt R5 đầu tiên qua smoke LWJGL3 (render, di chuyển, va chạm, nhận nhiệm vụ, chuyển cảnh, đánh chuột và EXP). Có ảnh menu/trại/hầm trong `build/r5-check/desktop-720p` ở 1366×768.
- Chrome/WebGL đã chạy menu R5 và luồng Trại → NPC → Hầm → quay về → đánh, có ảnh chụp vào `build/r5-check/web`. Lần đầu RPC `Runtime.enable` hết hạn. Lần chạy Chrome bằng hồ sơ kiểm thử riêng và `--no-sandbox` đi qua luồng bàn phím.
- `tools/R5UiSmoke.java` qua menu, kiểm tra Continue khi chưa có save, âm lượng được lưu độc lập theo kênh, khóa di chuyển khi pause, tiếp tục và hủy xác nhận thoát ở 960×540, 1280×720 và 1920×1080. Ảnh chụp trong `build/r5-check/desktop-960`, `desktop-1280` và `desktop-1920`. Mix âm thanh, fullscreen, alpha/pivot qua cả chuỗi animation, phối cảnh cổng, boss, inventory/forge, 128 frame thủ cung/phép và toàn bộ chiến dịch còn chờ kiểm tra.
- Luồng mở đầu và lưu đã qua smoke LWJGL3 cho bốn lớp. Kiểm tra HP của lớp đã chọn, chuyển cảnh, đòn địch gây tử trận, mất 3/30 xu một lần, mở lại từ file giữ trạng thái chờ hồi sinh và hủy Chơi mới giữ save cũ. Ảnh chụp `build/r5-check/save-hero-0` đến `save-hero-3`.
- `CombatSmoke` thêm ca đạn cần thời gian bay, một lần tiêu đạn, vật cản, splash và ngắt nạp. Giữ các ca búa, tích lực, đỡ/parry, XP và F2.
- `R5UiSmoke 1280 build/r5-check/chapter1 0 --chapter` xác minh đường Ch.I, bục cần gạt/phòng bí mật, chìa khóa, Cai ngục, `memory_1_seen`, cờ lore, 382 EXP và quay về Trại. Ca này đặt HP địch còn 1 trước khi thực hiện đòn thật, để kiểm tra commit và cổng. Lượt thắng boss từ đủ 330 HP và phối âm thực tế vẫn chờ kiểm thử.
- Chrome/WebGL đã chạy intro → Rogue → thức tỉnh → Trại → Hầm → bắn/nạp → pause, không có ngoại lệ JavaScript hoặc yêu cầu asset thất bại sau khi gắn favicon. Ảnh ở `build/r5-check/web-opening`.

## Quyết định và khoảng trống hiện tại

- Mô phỏng đạn dùng tầm và sát thương từ manifest. Vận tốc di chuyển đạn/bình được chọn theo nhịp ra đòn để khoảng bay có thể thấy; cần kiểm chứng gameplay. Đòn phụ còn dùng mốc charge chung từ MVP, animation của lớp dùng clip R5 riêng.
- Save desktop ghi một file JSON phiên bản vào `~/.ironbound/campaign-r5.json` bằng ghi tệp tạm cùng thư mục và thay thế nguyên tử. Continue dùng checkpoint đã an toàn, giữ cờ truyện, vật chứng đã tương tác và sổ thưởng. Web dùng Preferences theo origin. Độ bền, inventory, rune và giao dịch rèn cần mở rộng schema khi triển khai.
- Bàn giao có asset chông và lỗ hơi nhưng mục hazard chỉ có thời gian báo trước tối thiểu, thiếu kích thước vùng và sát thương cụ thể của hai bẫy Ch.I. Chưa gán sát thương tự đặt cho hai prop này.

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
