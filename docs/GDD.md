# Game Design Document

## Định hướng

IRONBOUND là Action Adventure RPG chơi đơn với góc nhìn ngang 2D phân tầng. Người chơi đi ngang, nhảy, lướt và leo thang để khám phá cả Trại Tro Tàn lẫn các vùng chiến dịch. Mỹ thuật là pixel art dark fantasy kết hợp steampunk.

Vòng chơi chính là **Thám hiểm → Chiến đấu → Thu thập → Chế tạo → Nâng cấp → Mở khóa khu vực mới**. Đường vòng, vật thể tương tác và manh mối môi trường giúp người chơi có lý do khám phá ngoài các trận đánh.

## Hub và Chương I

**Trại Tro Tàn** có lò rèn, thương nhân, kho đồ, NPC nhiệm vụ và cổng hầm ngục. Đây là điểm trở về sau các chuyến thám hiểm.

**Hầm ngục bị lãng quên** có lối vào, hành lang giam giữ, phòng bí mật và đấu trường Cai Ngục. Sau khi thu Mảnh Tàn Lửa, người chơi có thể nhận hợp đồng Hầm Sắt tại Trại để đạt cấp 5 và mở đường vào rừng.

Chương II–V lần lượt là **Rừng Máy Câm Lặng**, **Mỏ Tro Đỏ**, **Thành Phố Không Tiếng Búa** và **Lò Rèn Cuối Cùng**. Mốc triển khai và nghiệm thu nằm trong [tiến độ](PROGRESS.md).

## Điều khiển platformer mặc định

| Phím | Hành động |
| --- | --- |
| A/D | Đi ngang |
| W/S | Leo lên hoặc xuống trong vùng thang |
| Space, Shift, S + Space | Nhảy, lướt, rơi xuyên bục một chiều |
| Chuột trái, chuột phải | Đánh hoặc giữ tích lực, đỡ hoặc parry |
| F, R | Tương tác, nạp đạn |
| Q/E, 1/2, 3 | Kỹ năng lớp, vật phẩm nhanh, Rune đã khảm |
| Tab, M, J, Esc | Túi đồ, bản đồ, nhật ký nhiệm vụ, tạm dừng |

## Hệ thống

Trước hết hoàn thiện nhân vật, movement, animation, camera, collision, combat, AI và loot. Giai đoạn khám phá bổ sung map, tương tác NPC, hội thoại cùng nhiệm vụ. Giai đoạn RPG bổ sung túi đồ, trang bị, vũ khí, rune, chế tạo và nâng cấp. Tiến trình chơi đơn có thể lưu theo điểm nghỉ khi luồng khám phá đã hình thành. Co-op 1–4 người là giai đoạn riêng sau khi singleplayer ổn định.
