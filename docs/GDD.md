# Game Design Document

## Định hướng

IRONBOUND là Action Adventure RPG phiêu lưu và khám phá theo cấu trúc dungeon roguelite. Góc nhìn belt-scrolling 2.5D cho phép đi ngang và di chuyển theo chiều sâu trên mặt sàn. Mỹ thuật là pixel art dark fantasy kết hợp steampunk.

Vòng chơi chính là **Thám hiểm → Chiến đấu → Thu thập → Chế tạo → Nâng cấp → Mở khóa khu vực mới**. Đường vòng, vật thể tương tác và manh mối môi trường giúp người chơi có lý do khám phá ngoài các trận đánh.

## Hub và Chương I

**Trại Tro Tàn** có lò rèn, thương nhân, kho đồ, NPC nhiệm vụ và cổng hầm ngục. Đây là điểm trở về sau các chuyến thám hiểm.

**Hầm ngục bị lãng quên** có lối vào, hành lang giam giữ, phòng bí mật và đấu trường Mechanical Jailer. Trại và lối vào hiện đi được theo manifest. Phòng hầm rèn riêng dùng để thử camera, va chạm và combat.

Chương II–V lần lượt là **Rừng máy câm lặng**, **Mỏ tro đỏ**, **Thành phố không tiếng búa** và **Lò Rèn Cuối Cùng**. Phạm vi MVP dừng ở hub và Chương I.

## Điều khiển dự kiến

| Input | Hành động | Trạng thái |
| --- | --- | --- |
| WASD | Di chuyển trên mặt sàn | Đã có |
| Chuột trái | Tấn công thường | Đã có, thêm F để thao tác bằng bàn phím |
| Chuột phải | Đòn đặc biệt | Dự kiến |
| Space | Né | Đã có |
| E | Tương tác | Thợ trưởng và cổng hai chiều |
| I | Túi đồ | Dự kiến |
| M | Bản đồ | Dự kiến |
| J | Nhật ký nhiệm vụ | Dự kiến |
| Esc | Menu | Trở về menu từ hai đường chơi. Pause menu thuộc giai đoạn giao diện |

## Hệ thống

Trước hết hoàn thiện nhân vật, movement, animation, camera, collision, combat, AI và loot. Giai đoạn khám phá bổ sung map, tương tác NPC, hội thoại cùng nhiệm vụ. Giai đoạn RPG bổ sung túi đồ, trang bị, vũ khí, rune, chế tạo và nâng cấp. Tiến trình chơi đơn có thể lưu theo điểm nghỉ khi luồng khám phá đã hình thành. Co-op 1–4 người là giai đoạn riêng sau khi singleplayer ổn định.
