# Tiến độ IRONBOUND R5.2.1

Nhánh `r5/platformer-overhaul` tách từ `r5/campaign` tại `2b1fb29`. Kết quả kiểm tra và các điều kiện nghiệm thu nằm trong [QA_R521.md](QA_R521.md).

| Giai đoạn | Trạng thái |
| --- | --- |
| 1. Kiểm kê | Đã giải nén overlay vào `frontend/art-source/release-r521/IRONBOUND_R5_2_1_HANDOFF`, chạy verifier hai gói và đối chiếu 12 hợp đồng. |
| 2. Vật lý, camera và điều khiển | Đang triển khai phòng thử lối vào Hầm ở Developer Mode. Đã có kiểm tra mô phỏng cho sweep, thang, bục, nhảy, lướt và camera. |
| 3. Animation và lướt | Đang nạp atlas và binding cho bốn lớp với vũ khí lớp, cung và trượng. Kiểm tra chuyển động trong engine còn mở. |
| 4–5. Combat, hiệu ứng, AI | Đang chuẩn bị kiểm thử trong phòng thử. |
| 6. Nghiệm thu phòng thử | Chờ kiểm tra liên tục cả bốn lớp, âm thanh và các clip cảnh báo. |
| 7. Bản đồ | Đã kiểm kê 19 đề xuất. Chuyển chiến dịch sau khi phòng thử đạt yêu cầu. |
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
