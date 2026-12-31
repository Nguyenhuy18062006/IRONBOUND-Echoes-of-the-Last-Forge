# Dọn dẹp IRONBOUND R5.3

## Giai đoạn A

- Snapshot trước khi dọn ghi **12.449.219.786 byte**. Snapshot sau lượt build và quay QA kế tiếp ghi **10.369.842.665 byte**, giảm **2.079.377.121 byte** theo kích thước logic của tệp.
- Đã xóa **28 mục**, tổng **3.977.224.029 byte** theo sổ xóa. Chênh lệch snapshot bao gồm tệp do các build, app-image và video QA mới tạo.
- Trước khi xóa, nhóm theo kích thước rồi tính SHA-256 tìm **1.464 nhóm trùng** ngoài metadata Git. Các nhóm gồm cả runtime, cache, bản nhập và bản rollback cần giữ.
- Kiểm kê R5.3.1 ghi **194 nhóm PNG trùng byte** và **0 nhóm ảnh giống pixel nhưng khác dữ liệu đóng gói**. Nhãn `SOURCE_ART`, `BUILD_INPUT`, `ACTIVE_RUNTIME`, `REQUIRED_FALLBACK`, `TEST_ONLY`, `DUPLICATE`, `GENERATED_OUTPUT` và `UNKNOWN` nằm trong báo cáo máy đọc được.
- Đưa tiến độ R5, tiến độ R5.2.1 và QA R5.2.1 vào `docs`, cập nhật link và loại shortcut, EXE và JFR cục bộ ở gốc repo khỏi Git.
- Kiểm kê theo từng tệp và thư mục nằm trong `build/r53-visual/inventory-before.json`, `inventory-after.json`, `cleanup-a-removed.json`. Báo cáo phân loại và ảnh trùng ở `build/r531-qa/asset-audit/classified.json`. Lock đang mở và tệp build nhất thời được ghi trong `issues`.

### Dung lượng thư mục cấp gốc

| Thư mục | Trước (byte) | Sau (byte) |
| --- | ---: | ---: |
| `build` | 7.930.994.163 | 5.850.657.270 |
| `frontend` | 3.296.325.200 | 3.297.013.951 |
| `.git` | 390.284.584 | 390.284.584 |
| `.gradle` | 345.637.678 | 345.899.902 |
| `backend` | 33.548.428 | 33.548.428 |
| `docs` | 480.466 | 531.412 |
| `tools` | 172.638 | 178.708 |
| `gradle` | 49.306 | 49.306 |
| `database` | 24.907 | 24.907 |

### Các mục đã xóa

| Đường dẫn | Dung lượng (byte) | Lý do |
| --- | ---: | --- |
| `build/r521-final-qa/clean-checkout/frontend/core/build` | 799.008 | Đầu ra Gradle của snapshot QA cũ, tái tạo được. |
| `build/r521-final-qa/clean-checkout/frontend/html/build` | 507.801.590 | Đầu ra Gradle của snapshot QA cũ, tái tạo được. |
| `build/r521-final-qa/clean-checkout/frontend/lwjgl3/build` | 1.051.288.376 | Đầu ra Gradle của snapshot QA cũ, tái tạo được. |
| `build/r521-final-qa/clean-checkout/.gradle` | 445.381 | Đầu ra Gradle của snapshot QA cũ, tái tạo được. |
| `build/r521-final-qa/clean-checkout/build` | 128.156 | Đầu ra Gradle của snapshot QA cũ, tái tạo được. |
| `build/r4-check/chrome-2GTyI4` | 18.355.253 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r4-check/chrome-AlVxHI` | 7.037.084 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r4-check/chrome-BwZd8W` | 18.331.748 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r4-check/chrome-d7HAJr` | 7.047.343 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r4-check/chrome-hLoRKo` | 19.803.232 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r4-check/chrome-k87uJV` | 7.252.413 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r4-check/chrome-m7AHIX` | 7.256.533 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r4-check/chrome-Or6TKu` | 18.834.996 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r4-check/chrome-QqVcaG` | 7.252.353 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r5-check/web/chrome-eM8OLZ` | 49.414.505 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r5-check/web-dash-speed/chrome-iKNKmc` | 151.842.107 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r5-check/web-dodge/chrome-kCZSwp` | 151.036.938 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r5-check/web-opening/chrome-fC9poq` | 55.980.642 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r5-check/web-opening/chrome-p590LN` | 56.208.851 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r5-check/web-opening/chrome-RsRgM7` | 151.378.417 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r5-check/web-opening/chrome-RWaZwM` | 66.440.900 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r5-check/web-resumed/chrome-PcLMkm` | 151.482.220 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r521-checkpoint/presentation-web/chrome` | 226.191.708 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r521-checkpoint/session-web/chrome` | 226.266.988 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `build/r522-qa/web-art/chrome` | 247.299.418 | Hồ sơ trình duyệt QA cũ. Giữ ảnh, replay và script ở thư mục cha. |
| `frontend/lwjgl3/build/libs/lwjgl3.jar` | 254.136.000 | JAR build trùng với JAR trong installDist. |
| `frontend/lwjgl3/build/libs/ironbound-r521-preview.jar` | 251.823.659 | JAR preview trùng với JAR trong app-image R5.3. |
| `frontend/lwjgl3/build/windows-platformer/input` | 266.088.210 | Staging jpackage. Từng thư viện khớp với app-image R5.3. |

### 30 thư mục và 30 tệp lớn nhất trước khi dọn

| Thư mục | Byte | Tệp | Byte |
| --- | ---: | --- | ---: |
| `build` | 7.930.994.163 | `drive-download-20261220T102725Z-1-001.zip` | 315.187.952 |
| `frontend` | 3.296.325.200 | `frontend/lwjgl3/build/install/lwjgl3/lib/lwjgl3.jar` | 254.136.000 |
| `build/r521-final-qa` | 2.262.967.985 | `frontend/lwjgl3/build/libs/lwjgl3.jar` | 254.136.000 |
| `build/r521-final-qa/clean-checkout` | 1.963.120.962 | `frontend/lwjgl3/build/libs/ironbound-r521-preview.jar` | 251.823.659 |
| `build/r521-final-qa/clean-checkout/frontend` | 1.961.813.511 | `frontend/lwjgl3/build/windows-platformer/input/ironbound-r521-preview.jar` | 251.823.659 |
| `build/r5-check` | 1.622.252.054 | `build/r521-final-qa/clean-checkout/frontend/lwjgl3/build/install/lwjgl3/lib/lwjgl3.jar` | 205.001.128 |
| `frontend/lwjgl3` | 1.555.973.732 | `build/r521-final-qa/clean-checkout/frontend/lwjgl3/build/libs/lwjgl3.jar` | 205.001.128 |
| `build/r521-backup-20261225-195047` | 1.352.450.086 | `build/handoff/IRONBOUND_R521_ART_SOURCE_FOR_R522.zip` | 202.934.388 |
| `frontend/lwjgl3/build` | 1.298.230.290 | `build/r521-final-qa/clean-checkout/frontend/lwjgl3/build/libs/ironbound-r521-preview.jar` | 202.688.787 |
| `build/r521-final-qa/clean-checkout/frontend/lwjgl3` | 1.051.440.753 | `build/r521-final-qa/clean-checkout/frontend/lwjgl3/build/windows-platformer/input/ironbound-r521-preview.jar` | 202.688.787 |
| `build/r521-final-qa/clean-checkout/frontend/lwjgl3/build` | 1.051.288.376 | `build/windows-release/IRONBOUND-R521/app/ironbound-r521-preview.jar` | 202.688.787 |
| `frontend/art-source` | 732.105.075 | `build/r521-final-qa/clean-checkout/frontend/html/build/tmp/compileGwt/gwt2128803533599517187byte-cache` | 156.727.797 |
| `frontend/html` | 697.690.148 | `build/r521-backup-20261225-195047/r5-windows/IRONBOUND/app/ironbound-player.jar` | 127.631.386 |
| `frontend/html/build` | 697.681.909 | `build/r521-backup-20261225-195047/r5-windows-20261223/IRONBOUND/app/ironbound-player.jar` | 127.631.386 |
| `build/r521-checkpoint` | 655.832.672 | `build/r521-backup-20261225-195047/r5-windows-dash-speed/IRONBOUND/app/ironbound-player.jar` | 127.631.386 |
| `build/r521-final-qa/clean-checkout/frontend/html` | 507.807.295 | `build/r521-backup-20261225-195047/r5-windows-dodge-20261223/IRONBOUND/app/ironbound-player.jar` | 127.631.386 |
| `build/r521-final-qa/clean-checkout/frontend/html/build` | 507.801.590 | `build/r521-backup-20261225-195047/r5-windows-dodge-final/IRONBOUND/app/ironbound-player.jar` | 127.631.386 |
| `frontend/lwjgl3/build/libs` | 505.959.659 | `build/r521-final-qa/clean-checkout/frontend/html/build/gwt-unitCache/gwt-unitCache-b0f1d8ff8b7c2d5899ee057921ccbd556a3183d0-C90BB3B791D3293DB8D5BA1AB0A974D4-000001A2AD880F08` | 116.402.145 |
| `build/r522-qa` | 483.759.464 | `frontend/html/build/gwt-unitCache/gwt-unitCache-b0f1d8ff8b7c2d5899ee057921ccbd556a3183d0-C90BB3B791D3293DB8D5BA1AB0A974D4-000001A2AD7ED790` | 116.400.780 |
| `build/r521-final-qa/clean-checkout/frontend/lwjgl3/build/libs` | 407.689.915 | `build/r521-backup-20261225-195047/r5-windows/IRONBOUND/runtime/lib/modules` | 89.025.255 |
| `.git` | 390.284.584 | `build/r521-backup-20261225-195047/r5-windows-20261223/IRONBOUND/runtime/lib/modules` | 89.025.255 |
| `.git/objects` | 390.146.538 | `build/r521-backup-20261225-195047/r5-windows-dash-speed/IRONBOUND/runtime/lib/modules` | 89.025.255 |
| `build/r521-qa` | 371.848.553 | `build/r521-backup-20261225-195047/r5-windows-dodge-20261223/IRONBOUND/runtime/lib/modules` | 89.025.255 |
| `.gradle` | 345.637.678 | `build/r521-backup-20261225-195047/r5-windows-dodge-final/IRONBOUND/runtime/lib/modules` | 89.025.255 |
| `build/windows-release/IRONBOUND-R521` | 345.541.951 | `build/windows-release/IRONBOUND-R521/runtime/lib/modules` | 89.025.255 |
| `build/windows-release` | 345.541.951 | `IRONBOUND_R5_2_1_PLATFORMER_HANDOFF.zip` | 83.352.534 |
| `build/r5-check/web-opening` | 340.208.554 | `.gradle/tool-home/wrapper/dists/gradle-9.4.1-bin/arn2x92ynaizyzdaamcbpbhtj/gradle-9.4.1/lib/kotlin-compiler-embeddable-2.3.0.jar` | 57.669.576 |
| `.gradle/tool-home` | 323.862.977 | `IRONBOUND_R53_ART_LIGHTING_RC1.zip` | 30.069.846 |
| `frontend/art-source/release-r5` | 318.109.478 | `backend/build/libs/backend.jar` | 27.667.062 |
| `frontend/art-source/release-r5/IRONBOUND_R5_1_0_HANDOFF` | 318.108.346 | `frontend/node_modules/@rolldown/binding-win32-x64-msvc/rolldown-binding.win32-x64-msvc.node` | 27.576.320 |

## Giới hạn asset và bản giữ lại

- `frontend/assets/characters/smith-motion.png` là atlas 384 × 108 của prototype ở `572505c`. `DeveloperRoom` nạp trực tiếp qua `load("characters/smith-motion.png")`. Shell React bật `data-report-runs` để chạy phòng F2 và bảng điểm. Dữ liệu đó được giữ cho shell kiểm thử và bị loại khỏi `installDist`, Web standalone và EXE platformer. Các sprite R4 ở `exploration` phục vụ hồi quy trực tiếp `R4Smoke` và quy trình nhập gốc. Gameplay vẫn đọc `scenes.json` cùng font tiếng Việt có giấy phép đi kèm.
- Đã xóa `frontend/assets/exploration/main-menu.png` (903.739 byte) trong lượt R5.3.1. Chỉ importer R4 còn khả năng xuất tên này. Dùng nguồn `IRONBOUND_Dark_Forge_Menu_Background.png` và cùng phép crop/resize Lanczos đã tái tạo được toàn bộ pixel. Menu đang chạy lấy nền và logo từ R5.
- Giữ ZIP gốc, art nguồn, bằng chứng hình ảnh và video duy nhất, save, backup lùi và cây mã snapshot QA. Các app-image R5 lịch sử có `core.jar` khác nhau dù dùng chung nhiều thư viện. R5.2.1 và R5.2.2 vẫn cấp hoạt ảnh, đòn địch, môi trường và VFX cho R5.3.1.
- `tools/check_runtime_assets.py` đối chiếu manifest và alias Web với tệp thật. Hồi quy, build Desktop, stage app-image và build Web đã chạy sau khi dọn và thay bộ lọc. Xem [QA](QA_R53.md).

| Payload R5.3.1 | Kích thước |
| --- | ---: |
| JAR `installDist` | 251.933.482 byte |
| JAR trong app-image Windows | 251.786.858 byte |
| Payload Web standalone | 255.421.669 byte |
| Toàn thư mục app-image Windows | 394.677.125 byte |

Đợt R5.3.1 dọn thêm 507.695.541 byte của app-image R5.3 đã được thay, thư mục ghép trùng với asset hiện tại và hai video dựng trung gian. Replay gốc dùng đối chiếu vẫn nằm trong `build/r53-visual/motion-review`.

Sau khi clone sạch qua Desktop và Web, đã dọn cây clone tạm, profile Chrome, công cụ dựng video tạm và ba đầu ra Gradle đã khớp SHA-256 với `installDist` hoặc app-image. Tổng dung lượng logic khi chốt kiểm kê là **9.890.499.503 byte**, ít hơn snapshot đầu **2.558.720.283 byte** dù đã bổ sung atlas, EXE và các video mới. Xem `build/r531-qa/asset-audit/workspace-final.json`, `cleanup-temp-validation.json` và `cleanup-stage-final.json`.

## Giai đoạn B

Sau nghiệm thu bốn lớp, migration chiến dịch và QA nội dung, chuyển payload đang dùng về các nhóm chức năng. Bước này gồm kiểm tra tham chiếu động, tương thích save, gỡ loader cũ, hợp nhất asset và kiểm build từ clone sạch. Kiến trúc đích lưu trong [kiến trúc](ARCHITECTURE.md).
