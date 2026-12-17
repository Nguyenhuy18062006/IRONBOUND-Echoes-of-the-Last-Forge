# Tiến độ thực tế

Ngày 17/12/2026, bộ R4 đã được giải nén, thống kê và đối chiếu với manifest. Client cùng dùng logic khám phá mới trong `frontend/core`.

| Hạng mục | Trạng thái | Bằng chứng |
| --- | --- | --- |
| Bộ nguồn R4 | Đã nhập và kiểm tra | 170 đường dẫn hợp lệ. Kích thước và SHA-256 khớp ở các mục có khai báo |
| Trại Tro Tàn và lối vào | Đã triển khai một phần | Native Smith, hai bối cảnh, đạo cụ, di chuyển hai trục, né, va chạm, nhận nhiệm vụ mở cổng và đi về |
| Giao diện tiếng Việt | Có trong luồng khám phá | Font bitmap có đủ glyph chuỗi HUD hiện tại |
| Giai đoạn 3, bước đầu | Né của Smith tiêu hao thể lực theo manifest | Thanh thể lực đổi khi né. Desktop kiểm tra tiêu hao một lần, hồi sau 450 ms, tốc độ hồi 20/giây và cửa sổ miễn nhiễm 40–200 ms. Cửa sổ miễn nhiễm đã có trong mô phỏng để hệ thống sát thương sử dụng khi tích hợp |
| Hai loop Trại Tro Tàn | Đã kết nối với cảnh | Smoke test desktop khởi tạo audio. Chất lượng nghe và mix chưa nghiệm thu |
| Desktop | Qua biên dịch Java và smoke test render/chơi LWJGL3 | Dùng JDK 26.0.1 và thư viện đã có trong dự án. Còn cảnh báo JNI/deprecation từ phiên bản thư viện |
| Web và phân phối Gradle | Qua build | `:html:standalone` và `:lwjgl3:installDist` hoàn thành với Gradle 9.4.1 và cache trong dự án |
| Chrome | Qua smoke test render/chơi | Bàn phím đưa Smith từ Trại Tro Tàn đến thợ trưởng, qua cổng và quay về. Ảnh chụp xác nhận hai cảnh |
| Combat chiến dịch, bốn lớp, vật phẩm, rèn, AI, boss, cinematic và lưu tiến trình | Chưa tích hợp | F2 mở phòng thử chiến đấu cũ. Lối vào chiến dịch đang dùng để kiểm tra di chuyển và chuyển cảnh |

Mục tiêu mở đầu hiện lưu trong phiên chạy. Nhấn Enter từ menu sẽ khởi tạo lại ở Trại Tro Tàn. Xem [kịch bản kiểm thử](TESTING.md) và [lộ trình](ROADMAP.md).
