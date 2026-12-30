# Animation và VFX chờ đối chiếu R5.2.2

Phạm vi kiểm kê là bộ R5.2.1, tám binding lớp × cung/trượng và chín binding địch. Các clip được ghi dưới đây cần đối chiếu trong game ở tốc độ thật. Một hàng có thể cần metadata hoặc ca chơi dù atlas đã có đủ frame.

| Nhân vật hoặc asset ID | Clip / dữ liệu cần bổ sung | Hiện trạng và cách kiểm tra |
| --- | --- | --- |
| `r521.hero.runebound.bow`, `r521.hero.runebound.magic` | `class.warrior.guardian` | Thiếu toàn bộ clip thi triển cầm cung/trượng. Kiểm tra tư thế cầm, pivot chân và thời điểm hiệu ứng phòng thủ. |
| `r521.hero.gadgeteer.bow`, `r521.hero.gadgeteer.magic` | `class.gadget.mine`, `class.gadget.mist` | Thiếu toàn bộ clip đặt thiết bị và phun sương với hai vũ khí chung. Kiểm tra điểm thả thiết bị và vị trí tạo sương. |
| Tám bộ `r521.hero.<lớp>.<bow/magic>` | `primary_attack`, combo 2/3, `guard_parry_sequence` | Đòn mặt đất và đỡ dùng clip R5.1 đã repack theo binding. Chưa có hai clip đòn nối riêng cho từng tổ hợp. Tách pha giữ/đỡ/phản kích khi có pose đúng động tác. |
| `enemy.rat` | `idle` | Binding gốc trỏ tới action R5.1 thiếu trong nhóm runtime. Phòng thử dùng pose đầu của `r521.enemy.rat/move` khi chuột đứng yên. |
| `r521.enemy.jailer`, `r521.enemy.grove_sentinel`, `r521.enemy.furnace_overseer`, `r521.enemy.final_forge_guardian` | `alternate_attack`, 4 frame mỗi clip | Có art. Cần ghép đúng attack ID với startup, active và recovery của từng boss, sau đó quay đủ phase. |
| Bốn bộ native và tám tổ hợp vũ khí | Socket đầu nòng, điểm nhả tên/phép, tay cầm và hai đầu vệt vũ khí | Atlas có pivot chân từng frame. Chưa có tọa độ socket từng frame được duyệt cho toàn bộ bộ vũ khí. Ưu tiên hai hướng, đổi clip, nhả đạn, parry và đòn trên không. |
| `r52.vfx_impact`, `r52.vfx_elements`, `r52.hitfx`, `r52.magicfx` | Vệt kiếm theo lưỡi, đường đạn/tên, điện thiết bị, sương và vụ nổ giả kim | Có sẵn các clip ứng viên. Cần kiểm tra từng sự kiện trong game về vị trí, lớp vẽ, thời lượng, giảm chớp/rung và khác biệt giữa đòn trượt với đòn trúng. |

Ledger nguồn có 105 mục cần xem trong engine. Số 1.160 là số frame trong manifest đóng gói. Khi duyệt, ghi asset ID, clip, chỉ số frame, thời điểm trong replay, hướng nhìn và tổ hợp lớp/vũ khí cho từng sai lệch. Không xác định số frame cần vẽ mới từ số frame đang thiếu khi thiết kế chưa chốt.
