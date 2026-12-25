# Tiến độ IRONBOUND R5.2.1

Nhánh `r5/platformer-overhaul` tách từ `r5/campaign` tại `2b1fb29`. Các mốc đã lưu gồm kiểm kê `58adf28`, vật lý `7ba458e`, atlas `e5fbc0d` và phòng thử `0e22688`. Kết quả kiểm tra và các điều kiện nghiệm thu nằm trong [QA_R521.md](QA_R521.md).

| Giai đoạn | Trạng thái |
| --- | --- |
| 1. Kiểm kê | Đã giải nén overlay vào `frontend/art-source/release-r521/IRONBOUND_R5_2_1_HANDOFF`, chạy verifier hai gói và đối chiếu 12 hợp đồng. |
| 2. Vật lý, camera và điều khiển | Phòng thử có trọng lực, va chạm, thang, bục một chiều, coyote, input buffer và đổi phím. Đã kiểm tra mô phỏng và input trên Desktop/Web. |
| 3. Animation và lướt | Đã nhập 56 asset với tọa độ atlas và pivot từ manifest. Đã chạy 12 tổ hợp lớp/vũ khí. Còn nghiệm thu đầy đủ 105 frame và các chuyển tiếp. |
| 4. Combat và hiệu ứng | Phòng thử chạy chuỗi ba đòn, đòn mạnh, đỡ/parry, đạn/nạp và tám kỹ năng theo contract. Có tàn ảnh, VFX trúng đòn, hitstop, giảm rung/chớp. Còn tinh chỉnh nhịp và hiệu ứng theo từng kỹ năng. |
| 5. Địch và boss | F10 chọn đủ chín loại có thông số gốc. Đã thử đòn mở đầu, cảnh báo và tuần tra ở tầng. Còn rà alternate attack, phase, tuyến di chuyển và cân bằng. |
| 6. Nghiệm thu phòng thử | 12 lượt Desktop qua nhảy, lướt, leo thang, rơi xuống và gây sát thương ở chỉ số chuẩn. Có bốn replay 60 FPS cho vũ khí lớp. Chưa qua cổng nghiệm thu art, mix và combat đầy đủ. |
| 7. Bản đồ | Đã kiểm kê 19 đề xuất và đối chiếu vị trí chân, đầu thang, đích đến. Chuyển chiến dịch sau cổng nghiệm thu phòng thử. |
| 8–9. RPG, giao diện, chiến dịch, Windows | Chờ kiểm tra tích hợp và cân bằng theo chỉ số chuẩn. |

## Giai đoạn 1

- Bản sao cục bộ tại `build/r521-backup-20261225-195047` gồm save Windows, năm thư mục phân phối đã có EXE, bản sao `tools/R4Smoke.java`, `tools/import_r4.py` và diff. Hai sửa đổi R4 có sẵn vẫn ở cây làm việc.
- Gói nền dùng bản đã giải nén đủ bốn PART và DOCS_UPDATE_01. Toàn bộ 12 hợp đồng overlay khớp từng byte với R5.1.0. Overlay khớp thứ tự asset của 63 props, 34 spawn và các đích thoát trong 19 cảnh canonical.
- Đã xem trang duyệt ở Chrome offline, cùng ảnh nền và contact sheet. Ledger ghi riêng 105 frame đã repack và 0 xác nhận trong game tại thời điểm bàn giao.
- Đã xác minh hai build nền ở commit gốc. Thêm `.gitignore` cho cây nguồn giải nén và hai tài liệu theo dõi của R5.2.1.

## Các quyết định triển khai

- Tọa độ chân dùng Y tăng xuống. Vật lý và camera chạy cùng nhịp 120 Hz, renderer nội suy vị trí. Khung nhìn 960×540.
- Giai đoạn thử dùng bố cục `dungeon_entry` trong Developer Mode. Phím F3 vào phòng thử, F5 đổi lớp, F6 đổi họ vũ khí và F7 đặt lại phòng. Developer Mode dùng dữ liệu phiên riêng.
- Giữ chi phí 20 thể lực, thời gian hồi theo nguồn hiện có và cửa sổ miễn nhiễm 40–200 ms. Tốc độ lướt suy giảm theo thời gian để đạt 205 px trong 200 ms ở đường trống.

## Các tệp triển khai

- `tools/import_r521.py` kiểm tra hash texture và xuất dữ liệu runtime. Loader `R521Assets.java` dùng rect/pivot, hướng gốc, chiều cao tham chiếu và lọc nearest.
- Package `platformer` giữ sweep, chuyển động, camera và đầu vào combat ở 120 Hz. `PlatformerView.java` dựng phòng thử từ từng nền, tile, bục, thang và prop. `PlatformerBindings.java` quản lý phím riêng và bắt xung đột.
- `ClassActions.java` dùng chung thực thi kỹ năng và tài nguyên Ember giữa chiến dịch R5 và phòng thử. `CombatWarnings.java` dùng cùng các vùng đòn canonical cho hai renderer.
- Các ca chạy lại nằm trong `tools/R521MotionSmoke.java`, `tools/R521CombatSmoke.java` và `tools/R521DesktopSmoke.java`. `tools/record_r521.py` ghi replay LWJGL3 60 FPS.

## Vào phòng thử

Chạy `frontend/lwjgl3/build/install/lwjgl3/bin/lwjgl3.bat --developer` ở gốc repo, rồi nhấn F3. Tab mở đổi phím. F4 hiện va chạm, F5 đổi lớp, F6 đổi vũ khí, F7 đặt lại, F8/F9 giảm hiệu ứng và F10 đổi địch. Phím L chuyển giữa ngưỡng thử cấp 1, 3 và 7 cho kỹ năng. Các lựa chọn thử giữ HP và sát thương gốc của địch.

Gói Windows thử nghiệm kèm JVM ở `build/r521-preview-windows/IRONBOUND-R521-Preview`. Giữ cả thư mục cùng `IRONBOUND-R521-Preview.exe`. Launcher mặc định vào Developer Mode.

Tiếp theo cần rà các clip trong [QA_R521.md](QA_R521.md), hoàn tất vòng kiểm tra combat, đường tiếp cận và âm thanh ở phòng thử, sau đó mới chuyển 19 cảnh với các tuyến nhiệm vụ canonical.
