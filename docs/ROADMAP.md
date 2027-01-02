# Lộ trình

| Giai đoạn | Phạm vi | Điều kiện chuyển tiếp |
| --- | --- | --- |
| 1. Nền tảng | Kiểm kê nguồn R4, kiến trúc và đóng gói client | Đường dẫn, dữ liệu và tài nguyên runtime được xác minh |
| 2. Game Core | Điều khiển, camera, va chạm và chuyển cảnh từ dữ liệu | Luồng vào trại, di chuyển và chuyển phòng ổn định trên Web/Desktop |
| 3. Combat | Bốn nhân vật, sáu họ vũ khí, tài nguyên chiến đấu và thời điểm trúng đòn | Chơi được từng bộ chiêu, miễn nhiễm và trạng thái. Kiểm tra đòn đánh xử lý đúng một lần |
| 4. AI và boss | AI theo loại, cảnh báo đòn, chuyển phase và phần thưởng | Phân biệt được dấu hiệu từng đòn và có cửa sổ né, phản công |
| 5. RPG | Lv.1–20, 77 vật phẩm, 31 công thức, trang bị, rune, độ bền và replay | Luồng loot, rèn và mở cấp đã qua ca thử xác suất, pity và giới hạn |
| 6. Chiến dịch | Năm chương, 19 cảnh, 3 nhiệm vụ cá nhân, 5 hợp đồng săn quái, cinematic và ba kết thúc | Kiểm lỗi chặn tiến độ và chức năng chung trước khi mở từng chương. Nghiệm thu tuyến chính, nhánh phụ, checkpoint, điều kiện cổng và ba kết thúc trước phát hành |
| 7. Trình bày | Menu, HUD, các màn quản lý, tiếng Việt, VFX, âm lượng theo nhóm | Nút bấm thực hiện hành động thật, sprite và audio được nghiệm thu hai nền tảng |
| 8. Tiến trình local | Save/Load, checkpoint và tử trận | Save giao dịch bảo toàn tiến trình, loot một lần và chi phí rèn |
| 9. Phát hành chơi đơn | Playtest, cân bằng và tối ưu Web/Desktop | Bốn lớp hoàn thành chiến dịch solo, báo cáo build và chơi thực tế |

MVP ưu tiên Trại Tro Tàn và Chương I. Windows Desktop là nền tảng chính. Web/GWT dùng chung gameplay để kiểm tra tính tương thích. Các thử nghiệm React/Vite và Spring Boot/H2 được giữ lại. Xác thực, MySQL, lobby và co-op 1–4 người thuộc giai đoạn online sau chơi đơn. Docker, Nginx, HTTPS và CI thuộc giai đoạn deployment.

Chiến dịch platformer phát triển từng chương và dùng chung core cho Desktop và Web. Đối chiếu mốc triển khai và bằng chứng tại [tiến độ hiện hành](PROGRESS.md). Phạm vi chơi đơn cho phép chọn một trong bốn lớp. Ba nhiệm vụ cá nhân vẫn là nhánh truyện tùy chọn.
