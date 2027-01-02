# IRONBOUND

- Đọc `docs/TASKS.md`, `docs/ROADMAP.md` và các tài liệu liên quan trước khi sửa một giai đoạn. Cập nhật trạng thái và ghi rõ cách kiểm thử sau khi thực hiện.
- Tận dụng các module Gradle hiện tại. Đặt gameplay dùng chung trong `frontend/core`; launcher GWT và LWJGL3 giữ vai trò tích hợp nền tảng.
- Giữ luật gameplay độc lập với render, input nền tảng và HTTP. Tạo package mới khi có trách nhiệm cụ thể.
- `frontend/art-source` là tài nguyên gốc. Giữ nguyên tệp nguồn và chỉ đưa phiên bản đã xử lý vào `frontend/assets`. Xin phép trước khi xóa mã nguồn, tài liệu hoặc tài nguyên gốc.
- Xử lý dung lượng mỗi lần nhận gói bàn giao theo [quy trình tài nguyên](docs/ASSETS_GUIDE.md#nhập-gói-bàn-giao). Kiểm tra gói gốc trên Google Drive và xác minh tích hợp trước khi dọn bản ZIP cục bộ.
- Dùng tiếng Việt cho tài liệu và thông báo làm việc. Dùng tiếng Anh cho tên class, phương thức, biến và package.
- Dùng tham chiếu để khảo sát kỹ thuật. Xây dựng bản đồ, nhân vật, giao diện và nhận diện riêng cho IRONBOUND.
- Trước khi kết thúc thay đổi gameplay, build `:html:standalone` và `:lwjgl3:installDist`, sau đó thử trên hai nền tảng khi môi trường cho phép. Phân biệt rõ kiểm tra build, kiểm tra render và kiểm tra chơi.
- Triển khai từng giai đoạn. Để xác thực, MySQL, multiplayer và deployment ở các giai đoạn đã định.
- Theo dõi các cổng nghiệm thu R5.2.1 trong `docs/REFACTOR_PLAN_R521.md`. Ghi bằng chứng build, render và thao tác riêng cho mỗi checkpoint ổn định. Sửa lỗi chặn tiến độ và kiểm chức năng chung của từng chương trước khi mở tuyến đó. Nghiệm thu đủ bốn lớp và 19 cảnh trước phát hành.
