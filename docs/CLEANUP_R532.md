# Dọn workspace IRONBOUND R5.3.2

Đợt dọn chính giảm dung lượng GamePixel từ **11.318.455.250** xuống **7.153.595.769 byte**, thu hồi ròng **4.164.859.481 byte** (4,165 GB). Sổ xóa ghi **5.615 tệp**, tổng kích thước trước khi xóa **6.422.303.799 byte**. Số ròng tính cả gói khôi phục nén, build lại và bằng chứng QA mới. Hai snapshot cùng loại trừ thư mục chứa sổ đo `build/cleanup-r532-final`. Dung lượng được tính từ kích thước tệp thực tế trong workspace.

Mốc gần nhất trước đợt này là 11.290.199.992 byte trong [tiến độ R5.3.2](PROGRESS_R532.md). `build/cleanup-r531/qa-directory-sizes.csv` ghi hai mốc lịch sử 12.449.219.786 và 9.890.499.503 byte. Đầu ra build và QA mới phát sinh giữa các mốc.

## Phạm vi đo

| Nhóm | Tệp trước | Byte trước | Tệp sau | Byte sau |
| --- | ---: | ---: | ---: | ---: |
| Tracked | 754 | 472.065.272 | 754 | 472.066.529 |
| Untracked | 0 | 0 | 2 | 7.361 |
| Ignored | 11.795 | 10.387.811.690 | 7.528 | 6.222.943.591 |
| Metadata và lịch sử trong `.git` | 1.549 | 458.578.288 | 1.549 | 458.578.288 |
| **Tổng** | **14.098** | **11.318.455.250** | **9.833** | **7.153.595.769** |

`git ls-tree` tại `8a2a1b4` xác nhận **597 tệp**, **137 thư mục** dưới gốc và **402.667.904 byte** blob, khớp số liệu reviewer. Đây là số liệu của cây tại một commit. Lịch sử và đối tượng Git được đo riêng trong workspace. `.git/objects` chiếm **458.420.686 byte**, trong đó Git báo 1.505 loose objects và chưa có packfile tại thời điểm đo. Giữ nguyên lịch sử.

| Thư mục | Byte trước | Byte sau |
| --- | ---: | ---: |
| `build` | 6.561.298.487 | 4.366.905.111 |
| `build/handoff` | 1.648.113.268 | 2.097.933.895 |
| `frontend` | 3.455.381.133 | 1.638.433.451 |
| `frontend/assets` | 276.294.165 | 276.294.165 |
| `frontend/art-source` | 732.105.075 | 732.105.075 |
| `frontend/node_modules` | 50.339.831 | 50.339.831 |
| `frontend/html/build` | 731.243.838 | 292.678.236 |
| `frontend/lwjgl3/build` | 1.386.389.848 | 285.054.893 |
| `frontend/lwjgl3/bin` | 276.302.129 | 0 |
| `.gradle` | 350.516.513 | 339.809.447 |
| `.git` | 458.578.288 | 458.578.288 |
| `backend` | 33.548.428 | 33.548.428 |
| `database` | 24.907 | 24.907 |
| `gradle` | 49.306 | 49.306 |

Dữ liệu local gồm [toàn bộ thư mục trước](../build/cleanup-r532-final/before-directories.csv), [toàn bộ thư mục sau](../build/cleanup-r532-final/after-directories.csv), [30 thư mục lớn nhất](../build/cleanup-r532-final/top-30-directories-before.csv), [30 tệp lớn nhất](../build/cleanup-r532-final/top-30-files-before.csv), [sổ tệp đã xóa](../build/cleanup-r532-final/deleted-files.csv) và [tổng hợp theo thư mục](../build/cleanup-r532-final/deleted-files-by-directory.csv).

## Đã xóa

- Bốn ZIP nguồn ở gốc dự án gồm `IRONBOUND_R5_2_1_PLATFORMER_HANDOFF.zip`, `IRONBOUND_R522_ART_RC1.zip`, `IRONBOUND_R53_ART_LIGHTING_RC1.zip` và `IRONBOUND_R531_DASH_PATCH.zip`. Cả bốn đã tích hợp, qua CRC và khớp SHA-256 Drive. Tổng **142.833.655 byte**. [Checksum](../build/cleanup-r532-final/source-zips-deleted.csv)
- Bảy app-image Windows cũ với **2.233 tệp**, gồm năm bản R5 trong `build/r521-backup-20261225-195047/r5-windows*`, bản A trong `build/r531-qa/windows-baseline-a` và bản B R5.3.1 ở đường chạy Windows cũ. Đã xác minh khôi phục từng tệp từ `build/handoff/windows-rollback-r5-r531.tar.gz`. Gói nén chiếm **509.511.143 byte**, SHA-256 `0a94d8fa7d2c1d61d561992342dacbc4dc7f7487aa6ab5b8b180a084737ee34d`. Đầu ra gốc chiếm **2.141.501.129 byte**. Khi cần, giải nén vào thư mục khôi phục riêng do gói dùng tên đường dẫn lịch sử.
- Đầu ra biên dịch, cache GWT, cache trình duyệt từ hai hồ sơ QA R5.3.1 và native cache. Xóa bản asset IDE trùng trong `frontend/lwjgl3/bin` bằng so SHA-256 với `frontend/assets`. Build mới giữ đúng Desktop installDist, Web standalone và app-image Windows QA.
- Xóa ảnh, video và tệp trích xuất QA trùng SHA-256 với bản trong ZIP R5.3.1 hoặc replay hiện hành. Giữ ZIP QA, video nguồn chưa có bản tương đương đủ thời lượng và công cụ tạo lại hồ sơ.

## Giữ lại và căn cứ

- Cây `frontend/art-source/release-r4` ở `8a2a1b4` gồm đúng **271 tệp / 194.060.321 byte**. Workspace có thêm `IRONBOUND_Runtime_Art_Audio_R4.zip` **11.406.052 byte**, tổng **272 tệp / 205.466.373 byte**. Đã băm đủ 272 tệp. Có 56 tệp giống byte với asset runtime và không có nhóm trùng nội bộ R4. Giữ cây nguồn của `tools/import_r4.py` và ZIP nguồn chưa có checksum Drive được xác minh. `DeveloperRoom` còn nạp `characters/smith-motion.png` cho phòng F2. [Kiểm kê SHA-256 R4](../build/cleanup-r532-final/r4-art-source.csv)
- Giữ **một EXE QA R5.3.2** tại `build/windows-release/IRONBOUND-R53/IRONBOUND-R53.exe` cùng Java runtime. Giữ các ZIP QA R5.3.1, Dash B và Idle R5.3.2. Giữ `drive-download-20261220T102725Z-1-001.zip` và `IRONBOUND_R521_ART_SOURCE_FOR_R522.zip` vì chưa xác minh có bản sao khớp. ZIP Idle Patch trong Downloads nằm ngoài GamePixel. Import lại lần kiểm tra báo 0 tệp đổi.
- Giữ React/Vite và `node_modules` cho `:html:dist`, đường đóng gói static content của Spring Boot. `npm.cmd run build` đã chạy qua. Giữ dependency tải sẵn trong `.gradle/tool-home` để build offline. `gradle/wrapper/gradle-wrapper.jar`, `gradle-wrapper.properties`, `gradlew` và `gradlew.bat` đều tracked. Kiểm tra bằng `git check-ignore --no-index` chỉ thấy khớp trên đường dẫn cache `.gradle/`. Mẫu ignore mới cho ZIP đang ghi và gói khôi phục không được tính vào dung lượng đã thu hồi.
- Các nhóm trùng SHA-256 còn lại gồm bản đóng gói cần chạy, nguồn dùng cho importer và hồ sơ rollback. Tám tệp đang ghi hoặc bị khóa khi băm được ghi riêng. Cần so caller trước khi đổi mỗi đường dẫn. [Nhóm còn lại](../build/cleanup-r532-final/sha256-duplicates-after.csv) · [Tệp chưa băm được](../build/cleanup-r532-final/hash-unavailable.json)
- Đối chiếu Java, JSON, atlas, shader và Gradle xác nhận các ID của đủ **19 cảnh**, đích các lối ra và ba hậu truyện. Sau khi cả 19 cảnh chuyển sang platformer và qua regression, kiểm tra lại caller của `Exploration`, save, UI, tài nguyên render, test và importer. Gỡ luồng cũ khi các đường vào và save cũ đã có đường thay thế đã kiểm chứng.

## Kiểm thử

- Build sạch `:core:r521Regression :lwjgl3:installDist :html:standalone` chạy đủ 16 tác vụ. Verifier qua 318 tệp runtime ở cả Desktop, Windows app-image và Web. Đã chạy EXE thật và xác minh vòng render LWJGL3. [Log build](../build/cleanup-r532-final/clean-build.log) · [Verifier](../build/cleanup-r532-final/runtime-assets.log)
- WebGL qua LITE/LIT, Dash, Pause, Settings và Developer F8. Desktop kiểm lại tap, hold, guard, xử lý trùng phím, lưu remap và Pause ở 960×540, 1280×720 và 1920×1080. [Web](../build/cleanup-r532-final/web-verified/result.log)
- Ba tổ hợp combo còn thiếu qua replay Clockwork Guard 74 HP. Cả ba nhịp có phát đòn và HP giảm. Sáu clip ở 1× và 0,25× cùng trace nằm trong [checkpoint R5.3.2](PROGRESS_R532.md#checkpoint-sau-cleanup-và-replay-ba-combo). Cổng bốn lớp và chiến dịch tiếp tục có hạng mục chờ nghiệm thu ở đó.

## Snapshot sau lượt HUD

Lượt build HUD kế tiếp tạo lại staging. Sau khi chạy kiểm thử và dọn **709 tệp sinh lại**, workspace còn **7.180.765.386 byte**, giảm ròng **4.137.689.864 byte** so với đầu đợt. Số lượt xóa cộng dồn là **6.324**, gồm các đường dẫn staging được tạo lại rồi dọn lần nữa. [Kiểm kê sau HUD](../build/cleanup-r532-final/after-hud-directories.csv) · [Sổ xóa staging sau HUD](../build/cleanup-r532-final/post-hud-staging-deleted.csv)
