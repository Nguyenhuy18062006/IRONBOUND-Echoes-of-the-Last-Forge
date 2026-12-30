# Kế hoạch refactor R5.2.1

Nhánh thực hiện là `r521/architecture-refactor`. Mốc lùi là `dccc25a92a1aca68305aa6449465df3053ec184d` trên nhánh trước. Xem [kiến trúc hiện tại](audit/CURRENT_ARCHITECTURE.md) và [nợ kỹ thuật](audit/TECHNICAL_DEBT.md).

| Mốc | Phạm vi | Cổng kiểm tra |
| --- | --- | --- |
| 0 · Kiểm toán | Chụp diff local, tái chạy build và ca mô phỏng nền. | Giữ nguyên hai tệp R4 đang sửa. Phân biệt kết quả checkpoint và ca kiểm tra mới. |
| 1 · Ranh giới | Đưa parsing encounter ra khỏi view. Tách audio khỏi settings UI, HUD khỏi controller chiến dịch. | Desktop/Web qua build. Kiểm tra cạnh phụ thuộc package và hồi quy HUD/âm lượng. |
| 2 · Session | Tách vòng tick, buffer và dữ liệu người chơi ra khỏi renderer ở Trại và Hầm. Tiến dần đến session dùng cho campaign. | So input replay trước/sau. Giữ HP, stamina, ammo, Ember, EXP, cooldown và cờ giữa scene trước khi đổi entry point. |
| 3 · Vật lý | Cố định mặt đứng liền nhau, profile entity và vòng đời rơi vực. | Test tường, trần, bục liền, khe, dash, thang, rơi và hồi sinh. Giữ số đo dash ở đường trống. |
| 4 · Đòn đánh | Tách định nghĩa từng combo và event gameplay. Ràng buộc các clip đã đối chiếu với timing và hitbox tạo ra được khác biệt thực tế. | Test HP trước/sau, số lần release, ammo/stamina, cửa sổ nối và tầm nhìn. Giữ đường đánh canonical chưa chuyển. |
| 5–8 · Cổng phòng thử | Kiểm tra animation, VFX, AI, save và các thao tác RPG với đủ 12 tổ hợp trước khi thay luồng sản phẩm. | Kiểm tra thật LWJGL3/WebGL. Log clip, ID đòn, các thiếu hụt dữ liệu và kết quả playthrough. |
| 9–10 · Migration | Chuyển dữ liệu từng cảnh sau cổng nghiệm thu. Đóng gói người chơi từ Main Menu khi New Game/Continue platformer ổn định. | Năm chương, ba kết thúc, save cũ/mới, cổng level, loot, forge và Windows. |

Giữ namespace hiện có và tách theo trách nhiệm có kiểm chứng. Mỗi thay đổi ổn định được build, kiểm tra và đẩy lên nhánh refactor theo từng commit. Trạng thái thực thi nằm trong [tiến độ](../PROGRESS_R521.md), kết quả ở [QA](../QA_R521.md).

## Sau nghiệm thu chiến dịch và chức năng

Đo dung lượng trước khi dọn. Kiểm tra caller, binding, manifest, nguồn duy nhất và bản sao ngoài project của từng ZIP dự kiến bỏ. Ghi đường dẫn, lý do xóa và dung lượng sau dọn. Rà vòng đời texture, dispose, cấp phát trong render và draw call bằng cùng cảnh/replay. Cổng kết thúc gồm clone sạch, build sạch Desktop/Web, chơi từ gói Windows chính thức duy nhất và commit cleanup riêng trên nhánh refactor.
