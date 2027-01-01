# Animation và VFX chờ đối chiếu R5.2.2

Phạm vi kiểm kê là bộ R5.2.1, tám binding lớp × cung/trượng và chín binding địch. Các clip được ghi dưới đây cần đối chiếu trong game ở tốc độ thật. Một hàng có thể cần metadata hoặc ca chơi dù atlas đã có đủ frame.

| Nhân vật hoặc asset ID | Clip / dữ liệu cần bổ sung | Hiện trạng và cách kiểm tra |
| --- | --- | --- |
| `r522.pose.runebound.bow.skill`, `r522.pose.runebound.magic.skill` | `class.warrior.guardian` | Binding và clip thi triển đã có trong R5.2.2. Cần đối chiếu tư thế cầm, pivot chân và thời điểm hiệu ứng phòng thủ trong runtime hai nền tảng. |
| `r522.pose.gadgeteer.bow.skill`, `r522.pose.gadgeteer.magic.skill` | `class.gadget.mine`, `class.gadget.mist` | Binding và clip thi triển đã có trong R5.2.2. Cần đối chiếu điểm thả thiết bị và vị trí tạo sương trong runtime hai nền tảng. |
| Tám tổ hợp lớp cầm cung hoặc trượng | `primary_attack`, `combo_2`, `combo_3`, `guard_parry_sequence` | Đòn mở và đỡ dùng clip R5.1 đã repack. Combo 2/3 có clip riêng trong R5.3. R5.2.2 chia các frame vào các pha giữ, parry và phản kích. Cần kiểm khớp contact, socket và pose của từng pha. |
| `enemy.rat` | `idle` | Binding gốc trỏ tới action R5.1 thiếu trong nhóm runtime. Phòng thử dùng pose đầu của `r521.enemy.rat/move` khi chuột đứng yên. |
| `r521.enemy.jailer`, `r521.enemy.grove_sentinel`, `r521.enemy.furnace_overseer`, `r521.enemy.final_forge_guardian` | `alternate_attack`, 4 frame mỗi clip | Có art. Cần ghép đúng attack ID với startup, active và recovery của từng boss, sau đó quay đủ phase. |
| Bốn bộ native và tám tổ hợp vũ khí | Socket đầu nòng, điểm nhả tên/phép, tay cầm và hai đầu vệt vũ khí | Atlas có pivot chân từng frame. Chưa có tọa độ socket từng frame được duyệt cho toàn bộ bộ vũ khí. Ưu tiên hai hướng, đổi clip, nhả đạn, parry và đòn trên không. |
| `r52.vfx_impact`, `r52.vfx_elements`, `r52.hitfx`, `r52.magicfx` | Vệt kiếm theo lưỡi, đường đạn/tên, điện thiết bị, sương và vụ nổ giả kim | Có sẵn các clip ứng viên. Cần kiểm tra từng sự kiện trong game về vị trí, lớp vẽ, thời lượng, giảm chớp/rung và khác biệt giữa đòn trượt với đòn trúng. |

Ledger nguồn có 105 mục cần xem trong engine. Số 1.160 là số frame trong manifest đóng gói. Khi duyệt, ghi asset ID, clip, chỉ số frame, thời điểm trong replay, hướng nhìn và tổ hợp lớp/vũ khí cho từng sai lệch. Không xác định số frame cần vẽ mới từ số frame đang thiếu khi thiết kế chưa chốt.

## Điểm nhả đạn trong R5.3.2

Checkpoint sau đã đo và ghép socket cho bốn clip Magic trên không. Các hàng Magic dưới đây ghi hiện trạng trước khi sửa. Xem [ảnh đo](../build/qa/r532-final/sockets/air-staff-tips.png) và [replay sau khi sửa](../build/qa/r532-final/air-magic-replays). Hàng Rogue Native vẫn cần tích hợp điểm phát vật lý.

Bốn clip Bow trên không đã ghép `release` ở frame 18 từ gờ đặt tên. [Ảnh đo](../build/qa/r532-final/sockets/air-bow-18.png) · [Replay đại diện](../build/qa/r531/r532-air-bow-visual) · [Frame WebGL](../build/qa/r532-final/web-air-bow-verified/bow-air.png).

| Lớp và vũ khí | Binding runtime | Khung và hiện trạng | Ảnh replay |
| --- | --- | --- | --- |
| Smith · Magic | `r521.hero.smith.magic/air_attack` | Frame 16–19 thiếu `release`/`muzzle`. Đạn ra ở frame 18, thấp hơn đầu trượng. | [Frame nhả](../build/qa/r531/m4-air-magic-0/magic-air-release.png) |
| Runebound Warrior · Magic | `r521.hero.runebound.magic/air_attack` | Frame 16–19 thiếu socket. Đạn ra ở frame 18. | [Frame nhả](../build/qa/r531/m4-air-magic-1/magic-air-release.png) |
| Rogue Gunner · Magic | `r521.hero.rogue.magic/air_attack` | Frame 16–19 thiếu socket. Đạn ra ở frame 18. | [Frame nhả](../build/qa/r531/m4-air-magic-2/magic-air-release.png) |
| Gadgeteer · Magic | `r521.hero.gadgeteer.magic/air_attack` | Frame 16–19 thiếu socket. Đạn ra ở frame 18. | [Frame nhả](../build/qa/r531/m4-air-magic-3/magic-air-release.png) |
| Rogue Gunner · Native | `r53.hero.rogue.motion/combo_1` | Frame active 12 có `muzzle` (+49,5 px, +84,1 px tính từ pivot ở hướng phải). Vệt lóe ở nòng. Log hai viên cho gốc mô phỏng y = 610 tại sàn. | [Frame nhả](../build/qa/r531/m4-socket-rogue/projectile-release.png) |

Chạy `R521ArtSmoke --audit-projectile-sockets` với classpath smoke và thư viện Desktop để kiểm kê các clip bắn thường, tích lực, trên không và hai kỹ năng súng. [Danh sách theo frame](../build/qa/r532-final/sockets/full-coverage.txt).
