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
| Chrome | Qua smoke test render/chơi | Bàn phím đưa Smith từ Trại Tro Tàn đến thợ trưởng, qua cổng, quay về và vào lại để đánh chuột. Ảnh chụp xác nhận vùng báo chiêu, hiệu ứng búa và HP giảm khi trúng đòn |
| Combat chiến dịch của Smith | Lát cắt ở lối vào Hầm ngục | Ba chuột theo chân người chơi và khóa hướng lao cắn khi báo chiêu. Smith có đòn thường, tích lực, đỡ, parry, phản đòn và né thực sự chặn sát thương trong cửa sổ miễn nhiễm |
| Menu và phân phối | Tách chiến dịch khỏi Developer Mode | Bản chơi dùng menu Dark Forge. F2 chỉ bật trong lần chạy có `--developer` hoặc shell Web thử nghiệm có cờ rõ ràng. Continue hiển thị chưa khả dụng, Settings có công tắc âm thanh |
| Phòng thử F2 | Qua kiểm tra mô phỏng cả ba đợt | Tạo wave, đòn trúng, vàng/bình, thắng qua cổng, chơi lại và thua khi đứng yên |
| EXP chiến dịch | Bảng cấp 1–20 và thưởng chuột trong phiên | 18 EXP mỗi chuột, tối đa 54 EXP từ ba vị trí hiện có. Rời rồi vào lại không nhận lại EXP. Cấp tăng theo mốc tích lũy |
| Phần còn lại của combat và chiến dịch | Đang triển khai | Hai kỹ năng Smith mở ở cấp 3/7 cần vùng kiếm EXP tiếp theo. Ba lớp khác, họ vũ khí, loot chiến dịch, hành lang, boss và lưu tiến trình chưa tích hợp |

Mục tiêu mở đầu hiện lưu trong phiên chạy. Nhấn Enter từ menu sẽ khởi tạo lại ở Trại Tro Tàn. Xem [kịch bản kiểm thử](TESTING.md) và [lộ trình](ROADMAP.md).
