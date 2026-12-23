# Tiến độ IRONBOUND R5.1.0

Nhánh `r5/campaign` tiếp tục từ `a132d2a` (`feat: separate player launch from developer mode`). Hai thay đổi có sẵn trong `tools/R4Smoke.java` và `tools/import_r4.py` được giữ trong cây làm việc.

HEAD là `46ce546` (`feat: build R5 opening and Chapter I progression`). Mốc tài nguyên, HUD và cài đặt là `9cf68d2`. Xem [hợp đồng và checklist Master Prompt](docs/R5_MASTER_CHECKLIST.md).

| Giai đoạn | Trạng thái |
| --- | --- |
| 1. Audit và kiểm tra bộ bàn giao | Đã xác minh ZIP, các bản dữ liệu cùng tên, build nền và smoke test R4. |
| 2. Tài nguyên, renderer, viewport và camera | Menu và 19 scene dùng atlas R5, 14 nền composite, sắp lớp theo pivot chân, lật theo hướng gốc, bóng tiếp xúc và foreground/atmosphere riêng. Camera dùng khung cố định theo scene canonical. Cần rà soát tỷ lệ, độ đọc cảnh báo và cắt sprite ở tất cả scene. |
| 3. Menu, thiết lập, cinematic, chọn lớp và tutorial | Menu, bốn kênh âm lượng, thiết lập lưu cục bộ, pause, xác nhận thoát, cinematic mở đầu/thức tỉnh và màn chọn bốn lớp đã có. Bãi tập ở Trại dùng bia R5, đòn thường/đòn phụ thật, vòng báo trước để né và đỡ, hướng dẫn túi đồ/lò rèn và bỏ qua. Smoke qua đủ bốn lớp. Còn hướng dẫn loot/checkpoint, cách xem lại bài tập, đổi phím và kiểm tra fullscreen. |
| 4. Trại, NPC, tương tác, nhiệm vụ | Có tiến trình mục tiêu theo 19 scene, điều kiện cổng, sạp thương nhân, mua/bán, nghỉ, lò rèn, bảng bounty và ba nhiệm vụ cá nhân. Nhật ký J và bản đồ M dùng mục tiêu, lối nối và cổng từ dữ liệu. Kho Trại mở ngay tại tủ và lưu giao dịch cùng save. Cần kiểm tra thêm kho với trang bị, các tương tác phụ và trải nghiệm chơi thật. |
| 5. Combat, lớp, vũ khí và boss | Bốn lớp, chín loại địch, vùng cảnh báo định hình, phase Guardian, đòn hai nhịp, đỡ/parry, né, nạp và đạn bay đã nối. Mốc hiện tại thêm tám kỹ năng lớp, cung/phép, Rune, thuật làm chậm, giáp tạm thời, lá chắn và VFX. Kiểm tra riêng kỹ năng Lv.3/Lv.7, chính xác từng cửa sổ/phase, tám tổ hợp phòng thủ cung/phép, hành vi charge bản địa và cân bằng. |
| 6. RPG, rèn, độ bền và tử trận | Có 77 định nghĩa, 31 công thức, túi đồ, trang bị, hao mòn, phá hủy, sửa, bảo hộ, pity, khảm Rune và thưởng chương/bounty. RNG và thay đổi rèn lưu cùng giao dịch. Còn hiệu ứng ẩn, set, affix/reroll, hoàn thiện vật tiêu hao, kho, công cụ, cứu trợ vũ khí và các trường hợp migration. |
| 7. Chương I và save/load | Đường Trại → lối vào → hành lang → Cai ngục → ký ức → Trại đã qua smoke fixture. Có phòng bí mật, save phiên bản, Continue, xác nhận ghi đè, hồi sinh. Schema thêm inventory, rèn, độ bền, Rune/cooldown và lớp. Cần thử save cũ, file lỗi với dữ liệu gear, bẫy động và rương cứu trợ. |
| 8. Chương II–V | Đã nối dữ liệu cảnh, cổng Lv.5/9/13/16/18 và năm hợp đồng. Smoke Desktop đi qua cả tuyến, hai nhánh phụ và ba nhiệm vụ cá nhân với HP địch và XP kiểm soát. Cần thử bounty thất bại/rút lui, loot lặp và chơi từ đầu với bốn lớp. |
| 9. Cinematic, ending và credits | Đã nối bảy sequence, 11 still và ba ending theo cờ lore. Smoke Desktop chọn được cả ba kết thúc và xác nhận thiếu một vật chứng khóa Tái sinh. Đã qua ba trang hậu truyện của nhiệm vụ cá nhân, Continue giữa ending, credits và lưu lại ở Trại với nhánh Tái sinh. |
| 10. Kiểm thử tổng thể và phân phối Windows | Tạo app-image bằng `jpackage`, với EXE, ICO, JVM đi kèm và tài nguyên người chơi được lọc. EXE đã khởi chạy cửa sổ và nạp GLFW/libGDX. Còn nghiệm thu Explorer/Taskbar, fullscreen, mix và lượt chơi thực/cân bằng cả chiến dịch. |

## Gói nguồn và đối chiếu

- `drive-download-20261220T102725Z-1-001.zip` có đủ bốn PART, DOCS_UPDATE_01 và PART_INDEX. Kích thước, số mục và SHA-256 của bốn PART khớp chỉ mục.
- Giải nén vào `frontend/art-source/release-r5/IRONBOUND_R5_1_0_HANDOFF`, áp dụng DOCS_UPDATE_01 sau cùng. Kết quả là 285 tệp. Thư mục nguồn nằm ngoài danh sách tệp Git và ngoài thư mục runtime.
- Chạy `python -X utf8 frontend/art-source/release-r5/IRONBOUND_R5_1_0_HANDOFF/tools/verify_r5.py`. Bật UTF-8 để sửa lỗi đọc JSON tiếng Việt bằng bảng mã mặc định Windows. Verifier qua 284 SHA-256, 65 texture, 943 tham chiếu frame/cell, 19 scene, 77 item, 11 still và 45 audio.
- Đối chiếu từng byte các JSON MVP, Ch.II–V, cinematic và progression, cùng DOCX canon và Item Progression Codex có bản tương ứng trong repo R4. Tất cả đều khớp.
- 128 frame phòng thủ cung/phép đã được xuất ảnh đối chiếu trên đen/Trại/Hầm trong `build/r5-check/shared-defense`. Phát hiện nền alpha thấp ở hai atlas Rogue và vệt rìa tách khỏi thân ở một số frame Smith/Warrior. Trình nhập xử lý bản runtime với ngưỡng alpha thấp đến 16 và bỏ mảnh rời nhỏ sát mép. Giữ byte của tệp gốc. Còn kiểm chứng clip trong chuyển động, pivot và thời điểm parry trước khi nghiệm thu.

## Chuẩn hình ảnh do chủ dự án duyệt

| Concept | Dùng khi nghiệm thu |
| --- | --- |
| `Ironbound foundry boss battle and forge UI.png` | Khung chân dung và thanh HP/thể lực/EXP, cảnh báo đòn nằm trên sàn, nhịp hiệu ứng khi trúng, panel đồng và bố cục inventory/forge. Chỉ số, tên và phím trong hình là minh họa. |
| `Ironbound Heroes at the Ashen Forge.png` | Chiều sâu dọc sàn, nhân vật cân đối và cùng tỉ lệ với NPC, lớp đạo cụ tiền cảnh, đèn cam và nền xanh. Cảnh chơi chỉ có một hero điều khiển. |
| `Ironbound Forge Title Screen.png` | Nền lò rèn, logo góc trái, nút xếp dọc, màu tập trung hổ phách, viền đồng mảnh có họa tiết bốn góc. Dùng chung ngôn ngữ khung này trên các màn hình tiếp theo. |

- Dựng từng lớp bằng tài nguyên có ID trong R5, giữ concept ở vai trò đối chiếu. Menu dùng nền sạch, logo, viền và ba skin nút từ atlas. Chuột hover/nhấn và bàn phím dùng trạng thái thực. Chữ giao diện dùng font bitmap tiếng Việt hiện có, kiểu sans khác serif ở concept.
- Nền Trại R5 chứa lò rèn, sạp và cổng mở trong tranh. Dùng lớp nền cho hình tĩnh ở đúng khu vực đó để tránh nhân đôi hình. Độ lớn và phối cảnh cổng đóng còn cần đối chiếu khi nghiệm thu bản đồ. Tọa độ tương tác và footbox giữ theo dữ liệu logic.
- HUD dùng chân dung, HP/thể lực/EXP, đạn, Ember, kỹ năng khóa theo cấp/cooldown, Rune và thanh HP boss theo trạng thái. Túi đồ và lò rèn ghép từ panel đồng, nền R5, icon vật phẩm, số lượng/cost và tỷ lệ cơ chế thực.

## Kiểm tra đã chạy

- Build nền R4 bằng JDK 26.0.1, Gradle 9.4.1 và cache `.gradle/tool-home`. `:html:standalone` và `:lwjgl3:installDist` thành công. Gradle `test` báo `NO-SOURCE`; các ca thực tế nằm trong `tools/CombatSmoke.java` và `tools/R4Smoke.java`.
- Baseline R4 qua mô phỏng đòn búa, EXP, ba đợt F2 và smoke LWJGL3 người chơi/Developer Mode. Lượt R5 đầu tiên qua smoke LWJGL3 (render, di chuyển, va chạm, nhận nhiệm vụ, chuyển cảnh, đánh chuột và EXP). Có ảnh menu/trại/hầm trong `build/r5-check/desktop-720p` ở 1366×768.
- Chrome/WebGL đã chạy menu R5 và luồng Trại → NPC → Hầm → quay về → đánh, có ảnh chụp vào `build/r5-check/web`. Lần đầu RPC `Runtime.enable` hết hạn. Lần chạy Chrome bằng hồ sơ kiểm thử riêng và `--no-sandbox` đi qua luồng bàn phím.
- `tools/R5UiSmoke.java` qua menu, kiểm tra Continue khi chưa có save, âm lượng được lưu độc lập theo kênh, khóa di chuyển khi pause, tiếp tục và hủy xác nhận thoát ở 960×540, 1280×720 và 1920×1080. Ảnh chụp trong `build/r5-check/desktop-960`, `desktop-1280` và `desktop-1920`. Mix âm thanh, fullscreen, alpha/pivot qua cả chuỗi animation, phối cảnh cổng, boss, inventory/forge, 128 frame thủ cung/phép và toàn bộ chiến dịch còn chờ kiểm tra.
- Luồng mở đầu và lưu đã qua smoke LWJGL3 cho bốn lớp. Kiểm tra HP của lớp đã chọn, chuyển cảnh, đòn địch gây tử trận, mất 3/30 xu một lần, mở lại từ file giữ trạng thái chờ hồi sinh và hủy Chơi mới giữ save cũ. Ảnh chụp `build/r5-check/save-hero-0` đến `save-hero-3`.
- `CombatSmoke` thêm ca đạn cần thời gian bay, một lần tiêu đạn, vật cản, splash và ngắt nạp. Giữ các ca búa, tích lực, đỡ/parry, XP và F2.
- `R5UiSmoke 1280 build/r5-check/chapter1 0 --chapter` xác minh đường Ch.I, bục cần gạt/phòng bí mật, chìa khóa, Cai ngục, `memory_1_seen`, cờ lore, 382 EXP và quay về Trại. Ca này đặt HP địch còn 1 trước khi thực hiện đòn thật, để kiểm tra commit và cổng. Lượt thắng boss từ đủ 330 HP và phối âm thực tế vẫn chờ kiểm thử.
- Chrome/WebGL đã chạy intro → Rogue → thức tỉnh → Trại → Hầm → bắn/nạp → pause, không có ngoại lệ JavaScript hoặc yêu cầu asset thất bại sau khi gắn favicon. Ảnh ở `build/r5-check/web-opening`.
- Bản tích hợp trước hậu truyện build qua cả `:lwjgl3:installDist` và `:html:standalone`. `CombatSmoke`, `ForgeSmoke` và `R5UiSmoke --chapter` qua. Luồng chương I và bounty kiểm tra tổng 594 EXP, 105 xu, 13 phế liệu, rồi mở túi đồ, lò rèn và vào Chương II. Ảnh ở `build/r5-check/safe-point`.
- Sau khi nối hậu truyện từ `narrativeIntegration.epilogueByEnding`, `:lwjgl3:installDist` và `R5UiSmoke 960 build/r5-check/campaign 0 --campaign` qua. Ca thử dùng input thật để tương tác và ra đòn, đặt trước vị trí và HP địch, bổ sung XP ở cổng sau Chương II. Đây là kiểm tra đường đi/trạng thái, lượt chơi và cân bằng cần được đo riêng.
- Sau khi thêm nhật ký và bản đồ, cả hai build Gradle thành công. Smoke ở 1280×720 đã qua mở J, đổi sang M, trở lại gameplay và lưu khu đã khám phá sau Continue. Đã xem ảnh `build/r5-check/journal/journal.png` và `map.png`, bỏ tiêu đề chồng hàng đầu và chỉnh đường nối tắt qua nhánh phụ.
- Smoke với bản đóng gói đã qua gửi/lấy vật phẩm sau Continue, khóa Tái sinh khi thiếu hồ sơ thành phố, chọn riêng từng kết thúc và lưu đúng cờ. Ảnh ở `build/r5-check/final-paths`. Mỗi nhánh thay thế dùng một bản sao fixture ở checkpoint trước khi chọn.
- Smoke bãi tập qua Smith, Runebound, Rogue và Gadgeteer. Đòn trúng bia, tích lực, né theo vòng, đỡ và xem túi/rèn được kích hoạt bằng input. Chưa thử toàn bộ góc tiếp cận, vị trí camera và phối âm. Atlas `prop.training_target` dùng ô `dummy`, `dummy_marked` và `archery_target` từ nguồn R5, bố trí bãi tập trong vùng đi lại của Trại.
- Build `:lwjgl3:installDist`, `:html:standalone` và `:lwjgl3:stageWindowsPlayer` thành công. Chrome/WebGL đã chạy lại luồng Rogue từ menu đến chiến đấu và pause. `CombatSmoke` và `ForgeSmoke` tiếp tục qua.
- `tools/package_r5_windows.ps1` tạo `build/r5-windows/IRONBOUND/IRONBOUND.exe`. Lần chạy ẩn đã xác minh tiến trình sở hữu cửa sổ phản hồi, nạp `runtime/bin/server/jvm.dll`, `gdx64.dll` và `glfw.dll`. Smoke Rogue qua menu, lưu và tử trận khi chỉ dùng thư viện/tài nguyên trong `app` của app-image. Bộ cài đặt và nghiệm thu trực quan icon/fullscreen còn mở.
- App-image ở `build/r5-windows` là bản đã gửi để chơi thử. Giữ nguyên bộ này trong lúc chỉnh mã nguồn. Dùng `-Destination` khác để thử gói mới.

## Quyết định và khoảng trống hiện tại

- Mô phỏng đạn dùng tầm và sát thương từ manifest. Vận tốc di chuyển đạn/bình được chọn theo nhịp ra đòn để khoảng bay có thể thấy; cần kiểm chứng gameplay. Đòn phụ còn dùng mốc charge chung từ MVP, animation của lớp dùng clip R5 riêng.
- Save desktop ghi một file JSON phiên bản vào `~/.ironbound/campaign-r5.json` bằng ghi tệp tạm cùng thư mục và thay thế nguyên tử. Continue giữ checkpoint, cờ truyện, sổ thưởng, túi đồ, độ bền, Rune, hạng rèn và dữ liệu giao dịch. Nếu thoát sau lựa chọn ending và trước credits, Continue phát lại hậu truyện đã chọn. Sau credits, checkpoint là Trại. Web dùng Preferences theo origin.
- Bàn giao có asset chông và lỗ hơi nhưng mục hazard chỉ có thời gian báo trước tối thiểu, thiếu kích thước vùng và sát thương cụ thể của hai bẫy Ch.I. Chưa gán sát thương tự đặt cho hai prop này.

## Trạng thái Git tại mốc đi hết tuyến truyện

- Nhánh `r5/campaign`, HEAD `46ce546`. Các thay đổi R5 chưa commit gồm runtime JSON, atlas, nền, audio/chương và still đã xử lý trong `frontend/assets/r5`; gameplay, lưu, Forge, Inventory, lớp, Rune và tuyến truyện trong `frontend/core`; trình nhập và các smoke test. Hai thay đổi có sẵn của người dùng trong `tools/R4Smoke.java` và `tools/import_r4.py` được giữ. Tài liệu tổng hợp nguồn và phạm vi ở [checklist Master R5](docs/R5_MASTER_CHECKLIST.md).
- Tiếp theo cần hoàn thiện hiệu ứng trang bị, vật tiêu hao, hướng dẫn loot/checkpoint và lượt chơi thực của bốn lớp. Kiểm tra thêm hình ảnh, phối âm và fullscreen. Gói app-image có entry point riêng và chỉ gồm R5 cùng dữ liệu combat, font và audio đang được dùng.

## Điểm dừng sau khi gửi EXE chơi thử

- Bản đã gửi là `build/r5-windows/IRONBOUND/IRONBOUND.exe`. Giữ toàn bộ thư mục `IRONBOUND` để chạy với runtime Java kèm theo. Bản này qua smoke toàn tuyến, ba kết thúc và cổng Tái sinh, bãi tập bốn lớp, kho, nhật ký/bản đồ và khởi chạy Windows. Các bài tuyến truyện vẫn dùng fixture vị trí, HP địch và XP.
- Sau mốc EXE, cây nguồn thêm bình Ember, dùng bộ sửa chữa ngoài giao tranh, đếm độ bền khi đỡ theo lần đỡ thật, kiểm tra cấu trúc gear khi đọc save và hướng dẫn nhặt nhật ký/điểm hồi sinh. F1 cho phép tập lại ở Trại, Tab bỏ qua. Đợt thử vật tiêu hao đầu tiên dừng tại ca từ chối sửa đồ còn đầy vì fixture sử dụng búa đã mòn sau chiến dịch. Đã đặt độ bền đầy rõ ràng trong fixture. Bản `:lwjgl3:installDist` mới đã qua bước đóng gói. Theo yêu cầu dừng, đã ngắt lệnh khi Web đang biên dịch, trước khi chạy smoke trên mã mới nhất.
- Nhánh `r5/campaign`, HEAD `46ce546`. Git ghi nhận 102 mục thay đổi trước khi chốt mục này, gồm mã gameplay/UI/save, dữ liệu R5 đã xử lý, tài liệu, script và smoke test. Chưa tạo commit cho các thay đổi này. Giữ hai thay đổi có sẵn của chủ dự án ở `tools/R4Smoke.java` và `tools/import_r4.py`.
- Khi tiếp tục, chạy lại `:lwjgl3:installDist :html:standalone` và `R5UiSmoke 960 build/r5-check/updated-runtime 0 --campaign`. Kiểm tra save cũ và save hỏng. Tiếp theo xử lý hiệu ứng ẩn, set/affix, các công cụ, bình làm mát và cứu trợ đồ. Chông và lỗ hơi Chương I thiếu vùng sát thương và trị số cụ thể trong gói canonical. Cần thêm playtest đủ HP của boss, cân bằng bốn lớp, QA alpha/pivot/timing khi chạy, phối âm, fullscreen và icon Explorer/Taskbar.

## Nối lại ngày 23/12/2026

- Checkpoint `2244d6c` trên `r5/campaign` lưu các thay đổi R5 đã có từ `46ce546`. Hai thay đổi riêng của chủ dự án trong `tools/R4Smoke.java` và `tools/import_r4.py` vẫn nằm ngoài commit. Verifier qua 284 checksum, 65 texture và 943 tham chiếu frame/cell. Phần tiếp tục giữ nguyên điều kiện truyện, số liệu combat và đường dẫn đồ họa R5.
- Đã kiểm tra ba đường dùng vật phẩm bằng mô phỏng Desktop. Bình HP hồi 35, bình Ember hồi 30 và bộ sửa chữa cộng 20 độ bền khi đủ điều kiện. Dùng ở mức đầy không tốn vật phẩm. Thời gian hồi chung 2 giây, hồi HP chung 6 giây và hồi riêng từng loại được theo dõi độc lập, lưu cùng phần trang bị. Vẫn còn thiếu mô phỏng nhiệt của người chơi và nguồn burn theo dữ liệu, nên bình làm mát và vế giải burn của bộ sửa chữa chưa được nghiệm thu.
- Kiểm tra bản lưu từ chối kiểu/số lượng sai, trang bị sai lớp/ô hoặc thiếu cờ boss, hạng vượt trần, độ bền/bảo hộ sai và khảm cùng Rune vào nhiều vũ khí. Bản lưu cũ thiếu trường mới vẫn đọc được. Smoke menu xác nhận kho sai kiểu làm vô hiệu hóa Tiếp tục và giữ nguyên từng byte của bản lưu lỗi. Các kiểm tra khôi phục dữ liệu dùng bản lưu thử riêng.
- Đã nối và kiểm tra hai hiệu ứng ẩn hồi Ember. Mặt dây Tàn Lửa phát hiện sau 5 lần parry hợp lệ, hồi 6 Ember ở lần tiếp theo, chờ 5 giây. Ký Ức Valdren theo cờ cốt truyện, hồi 8 Ember khi cast Rune và chờ 12 giây. Đếm phát hiện và thời gian hồi đọc lại từ save, đồ hỏng không kích hoạt. Các hiệu ứng khác, school modifier, set và affix/reroll vẫn chưa đủ.
- `:lwjgl3:installDist`, `:lwjgl3:stageWindowsPlayer`, `:html:standalone`, Chrome smoke, `ForgeSmoke`, `CombatSmoke` và smoke LWJGL3 dùng tài nguyên trong app-image mới đã qua. Smith thắng cả ba chuột có HP chuẩn trong hầm đầu bằng input tự động, nhận 54 EXP và còn 83 HP khi thử tại 960×540. Ca này đặt vị trí tương tác ngoài trận để vào hầm, sau đó đánh bằng input, giữ HP/XP của quái theo dữ liệu. Ca tuyến I–V và ba kết thúc ở 1280×720 vẫn dùng fixture địch/XP. Cân bằng boss từ đủ HP, bốn lớp xuyên chiến dịch, đủ sáu họ vũ khí, kiểm tra toàn bộ item và nghe mix chưa nghiệm thu.
- Đối chiếu [ảnh game 1280×720 bên cạnh concept](build/r5-check/visual-resume/packaged-comparison.jpg). Menu giữ logo, viền đồng và bố cục nút dọc. Trại giữ chiều sâu sàn và nguồn sáng R5. Màn chọn lớp hiện đủ bốn sprite. Túi đồ và lò rèn dùng khung, icon và tỷ lệ đọc từ dữ liệu. Font sans, bảng chi tiết và hàng công thức vẫn đơn giản hơn concept. Chưa chốt pivot qua đủ animation, toàn bộ góc cửa sổ/fullscreen hoặc icon Explorer/Taskbar.
- Bản mới nằm riêng tại `build/r5-windows-20261223/IRONBOUND/IRONBOUND.exe`. Chạy từ thư mục gói xác nhận cửa sổ phản hồi và nạp JVM trong `runtime/bin/server/jvm.dll`, cùng GLFW/libGDX. SHA-256 EXE cũ vẫn là `D22E34552BF7964CA99C784E7E227133337A0C75F838E12B471B9627E29D73EC`. Launcher EXE của hai bản có cùng hash, mã game trong `app/core.jar` bản mới có SHA-256 `63E787B60C8CEBDFC1EBE45AF9F2D41B7B61BFA6ABD5F014918A49C6B7E524D8`.

### Phản hồi về lướt né

- Bản trước đo được 57,33 px logic trên đường trống. Space đứng yên dùng hướng di chuyển cuối, vì vậy có thể lướt theo chiều sâu và bị biên sàn chặn sớm.
- Bản sửa đặt quãng lướt 92 px khi đường trống và dùng hướng mặt khi nhấn Space đứng yên. Có thể giữ hướng để lướt ngang, sâu hoặc chéo. Vật cản vẫn chặn lướt. Giữ chi phí 20 thể lực, nhịp hồi và i-frame 40–200 ms.
- Bụi xuất từ điểm lướt, dư ảnh và đường gió bám quãng đường thực. HUD báo khi bị chặn bởi vật cản, thời gian hồi, thiếu thể lực hoặc đang vướng động tác. Thông báo né được đòn chỉ hiện khi vùng sát thương thực sự gặp cửa sổ miễn nhiễm.
- Smoke 960×540 kiểm tra bằng Space, vị trí trước/sau, chi phí thể lực, hướng lúc đứng yên sau khi đi lên, lượt nhấn lại trong cooldown và một lần lướt đụng biên. CombatSmoke xác nhận một đòn chạm i-frame phát sự kiện né thành công và sát thương trở lại sau khi hết miễn nhiễm.
- Bản sửa nằm tại `build/r5-windows-dodge-final/IRONBOUND/IRONBOUND.exe`. Đã xác nhận launcher nạp JVM đi kèm. Bản đóng gói qua smoke lướt và bãi tập Smith. Build Desktop/Web và smoke Chrome qua, gồm ảnh Rogue lướt trong hầm. [Đối chiếu ba khung hình Desktop trước và sau](build/r5-check/dodge-comparison.jpg). Lượt kiểm tra bãi tập bốn lớp trước thay đổi lướt cũng qua trên gói `build/r5-windows-20261223`.

### Tăng tốc khi bắt đầu lướt

- Space lướt tối đa 128 px logic và giảm tốc về cuối. Trên cùng đoạn sàn với Smith, sau 108 ms đi thường được 12,5 px, bản lướt 92 px đi được 29,9 px và bản mới đi được 79,2 px. Bản mới nhanh gấp 6,3 lần phím đi ở thời điểm đó. Rogue trên bản Windows đóng gói đạt 6,0 lần tốc độ đi của lớp này.
- Tăng độ rõ của bụi, dư ảnh và vệt lướt theo quãng đường thực. Kiểm tra va chạm dọc đường ở bước nhỏ để cú bứt tốc dừng trước footbox và biên. Giữ chi phí 20 thể lực, hồi chiêu 0,82 giây và miễn nhiễm 40–200 ms. Bãi tập chờ vòng cảnh báo kết thúc khi người chơi lướt ra ngoài tầm bia.
- `:lwjgl3:installDist`, `:html:standalone`, `CombatSmoke`, smoke lướt Desktop và smoke nhập phím Rogue trong Chrome đã qua. Cả bốn lớp qua bài né và đỡ ở bãi tập. Bản Windows ở `build/r5-windows-dash-speed/IRONBOUND/IRONBOUND.exe` đã khởi động với JVM đi kèm. [Đối chiếu ở mốc 108 ms](build/r5-check/dash-speed-comparison.png).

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
