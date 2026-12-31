# Tiến độ IRONBOUND R5.3.1

Checkpoint trên nhánh `r521/architecture-refactor` phát triển từ `8a2a1b4`. Phạm vi chơi hiện tại gồm Trại Tro Tàn và lối vào Hầm dùng cùng mô phỏng platformer 120 Hz. Cổng nghiệm thu bốn lớp quyết định thời điểm mở rộng 19 cảnh.

| Hạng mục | Tình trạng |
| --- | --- |
| Tài nguyên | R5.2.2 qua kiểm tra 24 PNG, 45 asset và 23 ID đòn. R5.3 RC1 qua verifier gốc với 688 frame. Bản vá R5.3.1 thay 24 frame dash và material cùng tọa độ trên các atlas Smith, Runebound và Gadgeteer. |
| Trình bày | Hai phòng có HUD gọn, thanh HP boss, shader Off/Lite/Lit và ánh trại khớp hình nền. Mốc tiếp xúc clip dùng thời điểm combat thực. |
| Dash | Bản A vẫn mặc định. Bản B tích phân đường cong chậm dần bậc hai. Cả hai đi 205 px/200 ms. Ba mẫu tàn ảnh lưu vị trí, frame và hướng từ cùng tick. |
| Idle | Một bộ chọn phase cho cả bốn lớp và ba họ vũ khí, dùng các khung vẽ sẵn và giữ pivot. Thử nhịp bình thường, cảnh giác, kiệt sức và hồi phục. |
| Tiếp xúc sàn | Bước chân trên đá/kim loại không tạo hạt. Bụi hay giọt nước có thể phát ở mốc đặt chân trên vật liệu phù hợp. Tiếp đất lấy vận tốc tại tick va sàn. |
| Đầu ra | Desktop, app-image Windows và Web standalone lọc asset F2. Shell React/GWT vẫn cần asset prototype cho phòng thử ba đợt. |
| Dọn dẹp | Giai đoạn A đã xóa đầu ra cũ và di chuyển tài liệu tiến độ vào `docs`. Cây asset theo chức năng thuộc giai đoạn B sau nghiệm thu gameplay và chiến dịch. |

Màn hình chính và các ảnh concept đã được đối chiếu với capture từ renderer. Cần tiếp tục đánh giá chất lượng từng clip qua video, bố cục arena boss và panel Forge trong luồng platformer, các phase địch, cân bằng chiến dịch và save/Continue platformer. Xem [QA](QA_R53.md), [kiểm kê](CLEANUP_R53.md), [art cần rà](MISSING_ART_R53.md) và [bàn giao](HANDOVER_R53.md).
