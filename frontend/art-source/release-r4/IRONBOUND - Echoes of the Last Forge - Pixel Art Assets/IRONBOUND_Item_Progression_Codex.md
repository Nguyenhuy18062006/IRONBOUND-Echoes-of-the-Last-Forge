# IRONBOUND — Gameplay, Quest, Combat & Forge
## Bàn giao triển khai Codex — manifest v2.4.0 (bổ sung r1: tử trận/checkpoint)

**Trọng tâm bản full:** đủ cơ chế thực sự hoạt động, có nhiệm vụ rõ, điều khiển phản hồi tốt, độ khó có thử thách nhưng công bằng. Không đặt mục tiêu kéo dài campaign bằng số phút. Chỉ số dưới đây là đề xuất để triển khai và playtest; không phải game đã hoàn thiện.

## 1. File và tích hợp

- `IRONBOUND_Item_Progression_Manifest.json` là source of truth bổ sung về item, Level/EXP, 19 nhiệm vụ theo các scene có sẵn + 3 nhiệm vụ đồng hành tùy chọn, 9 profile quái/boss, 4 lớp nhân vật, RNG Forge, độ bền, lượt chơi lại và co-op design contract.
- `4. Items, Runes & Crafting/IRONBOUND_Forge_Inventory_Atlas.png` là atlas 20 icon PNG alpha (1402×1122). Dùng rectPx chính xác ở newAssets, không chia đều 5×4. Icon cũ 32px vẫn lấy cell theo manifest MVP. 26 icon đã vẽ bổ sung và bind đúng ID trên 2 atlas mới `item.class_weapon_seals_hd` (16) và `item.shared_weapon_wards_hd` (10 item + 2 icon trạng thái UI): 9 vũ khí lớp, 4 Sử thi, 8 cung/trượng, 4 ấn boss, 1 ấn bảo hộ. Tọa độ rectPx phi đều đã đo; vẫn test ở 32px trong engine.
- Nạp MVP → Ch.II–V → Cinematic → Item Progression Manifest. Không overwrite asset manifest, source code hay cờ truyện đã có. Paths tương đối theo root thư mục assets thật. Giữ nguyên cinematic và scene/transition đã chốt.
- Giá trị mới chỉ là cấu hình thiết kế; đối chiếu animation contact frame và hitbox trong engine. Còn thiếu art runtime cho 3 lớp và VFX riêng cho một số kỹ năng. JSON ghi rõ nguồn concept, yêu cầu sprite sheet và fallback phát triển; không được tự công bố hoàn thành feature khi chỉ có placeholder.

## 2. Tiến trình nhân vật & nhiệm vụ

Người chơi tăng EXP/level và nâng đồ song song. Story-ready tier mở shop, công thức, bounty sau khi có cờ chương trước; bossForgeProgression tách riêng cấp trang bị và rank rèn; **cổng vào chương mới kiểm tra cả flag và level**. Không yêu cầu người chơi có legendary, affix đẹp, nâng +5 hoặc Rune bí mật mới được đánh boss.

| Cổng | Cấp tối thiểu | EXP tích lũy | Cờ truyện gốc |
|---|---:|---:|---|
| I | 1 | 0 | quest_ember_started |
| II | 5 | 530 | jailer_defeated_and_ember_collected |
| III | 9 | 1620 | grove_sentinel_defeated_and_coordinates_collected |
| IV | 13 | 3270 | furnace_overseer_defeated_and_energy_key_collected |
| V | 16 | 4875 | smith_identity_revealed |
| Boss cuối | 18 | 6120 | defense_clear_and_relay_disabled |
| Max Level | 20 | 7505 | không cờ bắt buộc |

Mỗi level +6 HP, +3 stamina, +2 Ember. Cứ 2 level thêm một attack, cứ 3 level thêm một defense, tính từ Lv.1. Smith Lv.1: HP100, STA100, Ember60; Lv.20: 214,157,98 trước cộng trang bị. Lớp khác dùng stat base riêng **cộng cùng bảng bonus**, không cộng lại từng hàng. Điểm perk từ hoàn thành Ch.I–IV và Lv.5/10/15/20, tổng 8 cho 9 perk lựa chọn. 8 kỹ năng riêng hai mỗi lớp mở ở Lv.3 và Lv.7, không tiêu điểm perk chung.

### Nhiệm vụ một cách có mục đích

Mỗi mission trong JSON có ID, scene, title, objective bắt buộc và tùy chọn, gợi ý thử thách, reward policy. Quest log hiển thị mục tiêu hiện tại và điều kiện chưa đạt. Gắn tới event/prop/flag thật, không dùng text làm khóa. Không sinh XP/reward thứ hai cho cùng nhiệm vụ.

| Chương | Nhiệm vụ / thử thách chính | Nhánh khám phá |
|---|---|---|
| Trại | Nhận nhiệm vụ, học đánh/né/đỡ, xem lò rèn | NPC, cửa hàng, kho đồ |
| I | Dọn chuột, lấy chìa, vượt chông/hơi nước, hạ Mechanical Jailer và lấy Mảnh Tàn Lửa | Cần gạt mở kho bí mật; blueprint + crest cho Rebirth |
| II | Dọn Root Scuttler, cắt rễ, kích hoạt relay, hạ Grove Sentinel và thu tọa độ | Nhà kính: Rune Đất + 2 lò xo đồng, không gate Rebirth |
| III | Thu quặng, né vent nhiệt, điều áp, hạ Furnace Overseer và nhận chìa | Trạm làm nguội: Rune Băng + repair_kit, không gate Rebirth |
| IV | Dọn đường thành phố, kích hoạt trạm nhớ, ghép ký ức và xác nhận Smith | Ghi chép, bàn rèn, prototype; không tiết lộ twist trước canonical event |
| V | Mở van, ngắt phòng thủ, đủ Lv.18, chiến đấu ba phase và tự chọn kết thúc | Hồ sơ cuối, rương tiếp tế một lần; checkpoint bounty trước boss |

Tổng 19 entry theo 19 scene đã có, bao gồm một số nhiệm vụ phụ, không tự tạo cảnh/asset mới. Điều kiện Rebirth không đổi: final_guardian_defeated + smith_identity_revealed + blueprint_collected + crest_collected + relay_record_collected + mine_memory_collected + city_record_collected. Destroy/Restore không cần điều kiện Rebirth; không tự chọn ending.

## 3. 4 lớp nhân vật (solo, tương lai co-op)

| Lớp | Chiến đấu | HP / stamina / Ember gốc | Điểm yếu |
|---|---|---|---|
| Smith Engineer | Búa nặng, AoE, phá guard, nện lò | 100 / 100 / 60 | Tầm gần, heavy cần canh thời điểm |
| Runebound Warrior | Kiếm, đỡ/parry, phản kích, bảo vệ | 112 / 110 / 50 | Ít AoE hơn Smith, dựa vào timing |
| Rogue Gunner | Song súng, đạn xuyên áp, trượt bắn | 85 / 110 / 55 | Máu thấp, reload 8 viên, bị địch truy kích |
| Gadgeteer Alchemist | Ném bình, bẫy áp suất, sương làm mát | 92 / 95 / 78 | Chậm, khó đánh mục tiêu đơn, tối đa 2 bẫy |

Bốn lớp đã có source art trong thư mục Characters. Smith là nhân vật chính theo canon; ba người còn lại được thiết kế là đồng hành của cuộc viễn chinh. Chọn một lớp khi bắt đầu, đổi ở trại ngoài giao tranh; một nhân vật active trong solo. Cinematic vẫn kể hành trình Smith, không biến cú twist thành thân phận mỗi lớp. Shared level, quest flags, ví/kho đồ, riêng equipment instances/resources/cooldown từng lớp. Không cộng chỉ số trang bị lớp không active. Kiểm tra kỹ ownerId, heroId, slotId.

### Sáu họ vũ khí: 4 chuyên lớp, 2 quốc dân

| Họ vũ khí | Thường | Hiếm | Sử thi | Huyền thoại |
|---|---|---|---|---|
| Smith — Búa | Búa rèn sắt (15) | Búa Tàn Lửa (30) | Búa Lõi Vệ Binh (37) | Emberbreaker (45) |
| Warrior — Kiếm | Kiếm máy (13) | Kiếm Khắc Rune (26) | Kiếm Rune Rừng Câm (32) | Oathkeeper (39) |
| Gunner — Song súng | Súng hơi (12) | Súng Áp Suất (24) | Song Súng Lõi Vệ Binh (30) | Ashwind Pistols (36) |
| Gadgeteer — Bình | Bình giả kim (12) | Bình Hỗn Hợp (24) | Bình Phản Ứng Rừng Câm (30) | Reactor Flask (36) |
| Quốc dân — Cung | Cung Tro Tàn (10) | Cung Xung Áp (21) | Cung Vệ Binh (27) | Cung Lõi Nhiệt (33) |
| Quốc dân — Trượng | Trượng Rune (10) | Trượng Tàn Lửa (20) | Trượng Rừng Câm (27) | Trượng Lõi Nhiệt (33) |

Số trong ngoặc là attack cơ bản; chỉ số chi tiết trong JSON. Cả bốn nhân vật đều phải tự rèn vũ khí chuyên lớp qua bốn tier. Hạ boss bằng bất kỳ lớp nào mở công thức cho cả đội, không tự cấp vũ khí cấp cao. Cung/trượng quốc dân cũng phải rèn từng tier và bất kỳ lớp nào đều dùng được. Một instance vật phẩm chỉ trang bị cho một nhân vật cùng lúc; đổi và chuyển gear ở ngoài encounter. Vũ khí chuyên lớp mạnh hơn cùng tier; cung/trượng đổi lối đánh, không thay thế toàn bộ ưu thế lớp.

**Cung quốc dân:** tấn công tầm 150px, hồi 620ms, 3 stamina và một projectile; đòn kéo dây 700ms, 22 stamina, hệ số attack 1,45. **Trượng quốc dân:** đòn phép cơ bản 110px, 650ms, 2 stamina; phép lan đòn phụ tốn 16 Ember, tối đa 3 mục tiêu. Đủ độ bền mới dùng được. Cung không có cơ chế nạp đạn của Gunner; trượng không tự hồi máu. Kỹ năng riêng cần vũ khí phù hợp: Smith nện/phá giáp cần búa, Warrior phản kích cần kiếm, Gunner xuyên áp/trượt bắn cần súng. Warrior thế hộ vệ và Gadgeteer bẫy/sương vẫn dùng được với đồ quốc dân. Không tạo thêm lớp thứ năm/sáu.

### Đồ quốc dân và thuộc tính ẩn theo trường phái

Toàn bộ giáp, mũ, găng, giày, khiên, phụ kiện, tool và Rune dùng chung qua các lớp. Chỉ số base tăng cho mọi lớp khi trang bị còn độ bền; hiệu ứng ẩn có điều kiện riêng theo vũ khí đang sử dụng. Ví dụ:

| Trang bị chung | Chỉ số cơ bản (mọi lớp) | Cách khám phá chỉ số ẩn | Hiệu ứng khi đúng trường phái |
|---|---|---|---|
| Găng da | +1 DEF, +1 ATK | 15 đòn thường cung hợp lệ | Giảm hồi đòn thường cung 6% |
| Mặt dây dẫn năng lượng | +15 Ember, giảm hồi Rune 8% | 12 lần phép phụ/Rune bằng trượng | Giảm chi phí Ember 10% cho phép trượng |
| Găng sắt | +5 DEF, +3 ATK | 12 đòn nặng búa | +6% sát thương đòn nặng búa |
| Kính bảo hộ | +5% crit | 10 lần nạp súng hợp lệ | Nạp đạn nhanh hơn: giảm thời gian nạp 8% |

Đúng trường phái được tính tiến độ khám phá và kích hoạt sau khi mở khóa; vũ khí khác vẫn nhận base stat nhưng bonus chuyên dụng không có hiệu lực. Hiện "???" khi chưa khám phá; nếu đã mở nhưng dùng vũ khí khác, hiển thị điều kiện chưa đạt. Không tính spam hủy động tác/đổi đồ để mở khóa. Các hiệu ứng ẩn cũ vẫn giữ nguyên. Đồ hỏng vô hiệu hóa chỉ số/hiệu ứng. Chỉ số phần trăm có cap, không cộng nhiều lần do equip/load.

77 item definition, 31 recipe, 21 hiệu ứng item/Rune chung (17 cũ + 4 điều kiện trường phái), 8 class abilities, 9 perk chung. Tất cả bốn lớp phải thắng solo; không khóa nhiệm vụ bằng lớp bắt buộc. Co-op là **định hướng kiến trúc cho sau**, chưa code server: combat entity + source/player ID, tối đa 4 slot, tránh singleton player, từng người sở hữu gear/hit/resource rõ ràng. Khi làm co-op, gợi ý scaling HP địch nhẹ 1.0/1.55/2.05/2.5 theo số người; giữ damage, điều phối mục tiêu/wave thay vì tăng all stats.

**Art còn thiếu:** ba lớp ngoài Smith có 7 PNG source pose mỗi lớp và 1 atlas core mới (16 pose/lớp), nhưng chưa xác nhận atlas runtime chuẩn. Đã vẽ core + special (idle/run/primary/secondary/guard/parry/dodge/hurt/defeat/2 class abilities, Gunner reload, Gadgeteer trap), 26 icon đã bind tọa độ, 32 pose cung/trượng và 4 chân dung. Cần chuẩn hóa runtime, locomotion/phòng thủ/tử trận tương thích cung/trượng, contact frame, projectile và test hiển thị. Không giả định các PNG nguồn là spritesheet frame-ready; runtime path/cell/anchor phải được kiểm tra trước release.

## 4. Độ khó, đủ khó nhưng không gian lận

| Địch | HP đề xuất / Defense | Vai trò | Thử thách |
|---|---:|---|---|
| Rat | 36 / 0 | Quấy rối | Lao cắn |
| Clockwork Guard | 74 / 8 | Chặn tuyến | Quét chém, húc phá thủ |
| Jailer | 330 / 14 | Boss I | Nện khóa, quét búa, lane khóa |
| Root Scuttler | 84 / 8 | Tấn công sườn | Lao xuyên rễ, bào tử slow |
| Grove Sentinel | 520 / 18 | Boss II | Charge, vùng rễ và bào tử |
| Cinder Driller | 144 / 20 | Khoan phá thủ | Lane khoan, vent nhiệt |
| Furnace Overseer | 700 / 22 | Boss III | Khoan, xả nhiệt, né vùng |
| Archive Warden | 180 / 18 | Tinh anh tầm xa | Tia hồ quang và phản công |
| Final Forge Guardian | 1050 / 24 | Boss V | 3 phase nện/quét, tia lửa, sóng vòng, nện đôi |

Mỗi đòn có damage, telegraph, hitZone, recovery, guardRule trong JSON. Tái sử dụng các animation attack có sẵn và khớp contact frame; không bịa art. Cú phá thủ có ký hiệu riêng; không đổi hướng sau telegraph lock. Mỗi vùng có đường tránh rõ; không đánh ngoài màn/camera, không stun-lock, không double hit do mỗi render frame. Quái có AI chọn tầm đánh/phối hợp sườn, giới hạn số địch dồn ép đồng thời. Boss có khoảng hở phản công, không tự tăng máu theo level người chơi; level cao/gear mạnh phải tạo lợi thế nhưng không được phép đứng yên spam dễ thắng.

Đề xuất giới hạn trong giao tranh: 3 lượt dùng bình hồi HP/bộ sửa chữa cho phòng thường hoặc toàn bộ bounty; 4 cho boss, chung cooldown hồi máu 6s, windup 650ms, bị đánh trước commit thì cancel. Không giới hạn ngoài giao tranh. Thử nghiệm trước khi chốt; không phải khóa cứng mức cân bằng. Stamina, parry, dodge, guard, heavy timing gốc tiếp tục từ MVP manifest.

Nghiệm thu bằng chơi thử cả 4 lớp ở đúng cấp, tối thiểu một lượt gear thường / một lượt gear mạnh, đo lỗi, sát thương, số lần hồi máu, thất bại, khả năng nhìn telegraph, tiến trình nhiệm vụ. Không dùng thời lượng làm mục tiêu ép hoàn thành, không kéo dài bằng tăng HP vô lý.

## 5. Replay/bounty: luyện cấp và farm có giới hạn

| Bounty | Base EXP | Reward thường | Hiếm | Sử thi | Huyền thoại |
|---|---:|---|---:|---:|---:|
| Hầm Sắt | 212 | 1 scrap, 10 xu | 0,35% | 0% | 0% |
| Rừng Câm | 330 | 1 copper_wire, 12 xu | 0,30% | 0,08% | 0% |
| Tro Đỏ | 427 | 1 hot_ore, 16 xu | 0,30% | 0,09% | 0,06% |
| Kho Lưu Trữ | 540 | 2 scrap, 18 xu | 0,25% | 0,10% | 0,08% |
| Lò Rèn | 635 | 1 hot_ore, 20 xu | 0,25% | 0,10% | 0,10% |

Mỗi bounty 2 biến thể wave dùng lại phòng đã clear. Separate encounter state; full clear mới atomic award. Bounty replay không reset quest/rương đặc biệt/Rune/ấn/phần thưởng boss đầu tiên. Sau khi clear, đúng một lượt roll gear: Huyền thoại → Sử thi → Hiếm → không rơi, các khả năng loại trừ nhau. Chỉ đồ thường thuộc pool phù hợp, đúng boss và chương đã mở, không grant vật chứng hay Rune. Loại bỏ item definition đã sở hữu trên cả đội và trong kho; pool rỗng thì không rơi, không roll lại. Nếu rơi thì instance mới rank 0, độ bền đầy, không khôi phục vũ khí đã mất. Không pity cho replay loot và không lưu/load để reroll. Không thể dùng bài cũ farm đồ cấp vượt boss.

| Chênh Lv. so với mức tối đa khuyến nghị | EXP | Xu/vật liệu thường | Multiplier tỷ lệ rare drop |
|---|---:|---:|---:|
| 0–1 | 100% | 100% | 1.0 |
| 2–3 | 75% | 50% | 0.75 |
| 4–5 | 45% | 25% | 0.45 |
| ≥6 | 20% | 10% | 0.20 |

Khuyến nghị max: Hầm 4, Rừng 8, Mỏ 12, Kho 15, Lò 17. Snapshot level lúc nhận bounty. Ví dụ Lv.13 replay Hầm: 42 EXP, 1 xu, 0 scrap; rare 0,35% × 0,20 = 0,07%. Được phép quay lại bài cũ, nhưng không có incentive farm đầu game thay vì vùng hợp cấp. Chỉ là cơ hội loot giải trí, không phải yêu cầu để vượt truyện.

## 6. Boss mở cấp đồ và rèn may rủi

### Bắt buộc vượt boss trước khi rèn cấp cao

| Mốc | Ấn boss nhận đúng một lần | Tier vũ khí mới cho cả 6 họ | Trần rank toàn cục |
|---|---|---|---:|
| Ban đầu | Không | Thường; trang bị Thường/Không phổ biến | +1 |
| Ch.I — Mechanical Jailer, lấy Mảnh Tàn Lửa | Ấn Rèn Ngục Sắt | Hiếm | +2 |
| Ch.II — Grove Sentinel, lấy tọa độ | Ấn Rèn Rừng Câm | Sử thi | +3 |
| Ch.III — Furnace Overseer, lấy chìa năng lượng | Ấn Rèn Lò Nhiệt | Huyền thoại | +4 |
| Ch.V — Final Forge Guardian | Ấn Rèn Cuối Cùng | Không thêm tier Thần thoại | +5 |

Archive Warden chương IV là tinh anh, không biến thành boss mới. Ký Ức Valdren và nhiệm vụ chương IV giữ nguyên. Ấn rèn nhận tự động theo cờ boss + mục tiêu canonical, vĩnh viễn mở công thức và không bị tiêu hao khi rèn. Ấn không bán, không vỡ, không rơi lại. Boss vẫn cấp các nguyên liệu chương cũ. Không phát miễn phí đồ cao cho tất cả lớp; mỗi vũ khí có công thức, nguyên liệu và lần rèn riêng. Cấp cao không thay được điều kiện boss. Mọi nguồn gear (craft, shop, replay, reward) đều kiểm tra cờ boss và availableChapter gốc.

Rank hiệu lực = min(trần boss, trần rarity): Thường +1, Không phổ biến +2, Hiếm +3, Sử thi +4, Huyền thoại +5. Rank chuyển qua tiến hóa; cấp đồ khác rank cường hóa. +5 chỉ mở sau boss cuối. Ấn cuối được cấp im lặng trước UI lựa chọn ending; để +5 có chỗ sử dụng, đề xuất triển khai menu trại/hợp đồng chơi lại sau khi chọn ending, không thay ending đã chọn, không reset truyện, không thêm bản đồ. Đây là tính năng cần code, chưa có trong game. Không yêu cầu +5, RNG may mắn hoặc đồ Huyền thoại để thắng boss chính.

### Phá hủy cực hiếm nhưng thật sự mất đồ

Rèn công thức thường 100%; nâng tier và rank có RNG. Một lượt RNG basis-point duy nhất phân thành 3 kết quả loại trừ nhau. Hiển thị 3 xác suất, chi phí và pity trước xác nhận; persist attemptId/seed/sequence và commit nguyên tử trước feedback. Không reload để reroll. Không có tiền thật.

| Cường hóa | Thành công | Không thành công, giữ đồ | Phá hủy mỗi lần* | Pity sau N fail |
|---|---:|---:|---:|---:|
| +1 | 90% | 10% | 0% | 2 |
| +2 | 75% | 25% | 0% | 2 |
| +3 | 55% | 44,95% | 0,05% | 3 |
| +4 | 40% | 59,90% | 0,10% | 3 |
| +5 | 25% | 74,80% | 0,20% | 4 |

| Tiến hóa | Thành công | Thất bại an toàn | Phá hủy mỗi lần* | Pity sau N fail |
|---|---:|---:|---:|---:|
| Thường → Hiếm | 75% | 24,98% | 0,02% | 2 |
| Hiếm → Sử thi | 55% | 44,95% | 0,05% | 3 |
| Sử thi → Huyền thoại | 40% | 59,90% | 0,10% | 3 |

*Đây là xác suất trên mọi lần rèn khi chưa đến pity, không phải xác suất bên trong thất bại. 0,20% nghĩa là khoảng 1/500 lượt xét xác suất, không đảm bảo đúng 500 lượt mới vỡ. Pity đảm bảo lần hợp lệ tiếp theo thành công, xác suất phá hủy bằng 0. Các con số đề xuất cần playtest.*

Phá hủy xóa vĩnh viễn đúng instance, rank, affix, độ bền và chỉ số liên quan; Rune đã khảm trả vào kho một lần, vẫn giữ wear. Thất bại an toàn giữ đồ nhưng mất một phần vật liệu thường và xu. Pity giữ qua tái chế tạo, không xóa bằng đổi nhân vật. Nếu mất hết vũ khí chuyên lớp, thợ cấp lại đúng một vũ khí khởi đầu yếu, bound, rank 0, không affix; không phục hồi đồ đã mất. Cung/trượng rèn lại từ công thức Thường. Các nguyên liệu tiêu hao trong cả sáu họ có nguồn mua hoặc farm, không đốt Relay Core hữu hạn để nâng Huyền thoại; ấn boss là quyền mở khóa tái rèn, không phải vé chỉ dùng một lần. Cường hóa vũ khí +2 ATK/rank, trang bị +1 DEF +2 HP/rank.

### Ngẫu nhiên affix (đề xuất)

Gear rare 1 affix, epic/legendary 2. Pool 10 thuộc tính: crit, attack, defense, HP, stamina cost, armor penetration, damage vs boss, hút HP nhỏ có CD, Ember và kháng nhiệt. Pool ID không trùng, có cap stat toàn bộ và không proc đệ quy; effect rng không chết oan. Reroll 1 slot tại forge cấp 7, tốn 35 xu+3 scrap+1 copper_wire, 65% thành công, pity 3 fail. Fail giữ affix cũ nhưng mất chi phí; reroll không phá gear. Chỉ roll khi craft thành công/nhận gear lần đầu, không roll khi equip/load. Tất cả odds có thể tune sau playtest.

## 7. Độ bền, vật phẩm tiêu hao và kinh tế sửa chữa

| Hiếm | Độ bền đầy của gear |
|---|---:|
| Thường | 80 |
| Không phổ biến | 100 |
| Hiếm | 120 |
| Sử thi | 140 |
| Huyền thoại | 160 |

| Hành động hợp lệ | Hao độ bền |
|---|---|
| Vũ khí tấn công thường | −1 sau mỗi 3 attackId đã commit, kể cả đánh trượt |
| Đòn nặng / kỹ năng gây damage bằng vũ khí | −1 mỗi lần dùng đã commit |
| Giáp mũ/áo/găng/giày | −1 mỗi 4 lần thực nhận HP damage |
| Khiên | −1 mỗi 3 lần block thành công |
| Phụ kiện | −1 mỗi 5 lần cast Rune hoặc mỗi 10 lần nhận HP damage, đếm riêng |
| Rune Lửa/Băng/Đất (40), Sét (50) | −1 mỗi lần cast thực sự |
| Cờ lê (60) | −1 mỗi lần tháo dỡ hợp lệ, kể cả không roll thêm scrap |
| Van điều áp (80) | −1 lần proc thực sự giảm nhiệt |
| Đèn (60) | −1 mỗi 20 giây bật trong world không pause, tự tắt khi hỏng |

Một đòn nhiều mục tiêu/loạt súng chỉ đếm một lần; không wear do action hủy, render frame, DoT lặp hoặc menu. Đồ dùng chung vẫn hao theo instance thật, không reset khi đổi lớp/đổi món/save/load. Chết, hụt trận, bỏ bounty vẫn giữ wear và vật phẩm đã dùng. Rune rỗng độ bền không thi triển được, tool mất công dụng hoặc bị phá hủy. Đèn không phải chìa khóa nhiệm vụ.

**Trên 20%:** đủ chỉ số. **Từ 1–20%:** còn 75% chỉ số gear; **≤5%** cảnh báo nguy cấp. **Về 0%:** xử lý ngay sau hành động cuối cùng đã commit, không roll xác suất.

| Đối tượng khi về 0% | Kết quả |
|---|---|
| Vũ khí, giáp, khiên, phụ kiện, dụng cụ không có bảo hộ | Phá hủy 100%, xóa instance, rank, affix và hiệu ứng. |
| Trang bị có một ấn hoặc lõi bảo hộ đang hoạt động | Tiêu hao charge, giữ nguyên instance ở độ bền 0, vô hiệu hóa mọi công dụng đến khi sửa. |
| Vũ khí Huyền thoại (cả 6 họ) mới nhận/rèn | Có một charge bảo hộ ban đầu (lõi tự nhiên, hoặc ấn đã chuyển), không tự hồi sau sửa. |
| Rune Lửa/Băng/Đất/Sét độc nhất | Không bị xóa, chỉ hỏng tại 0; cần sửa mới cast được. |
| Vật chứng và ấn boss | Không có wear; không biến mất, không thể dùng làm nguyên liệu. |

Rune đã khảm được trả về kho một lần nếu vũ khí biến mất, giữ nguyên độ bền Rune. Đòn khẩn cấp attack 8 không proc/Rune để thoát. Cờ lê, van, đèn rèn lại từ công thức ban đầu (không giới hạn 1 lần toàn save, giới hạn 1 instance đang sở hữu). Mất hết vũ khí chuyên lớp được cấp lại đúng vũ khí starter yếu như mục 6; không phục hồi rank/affix. Không tạo vòng lặp kinh tế bằng vỡ đồ. Memory Crystal là phụ kiện thưởng truyện tùy chọn (không phải vật chứng); phá hủy mất thật, nên cân nhắc bảo hộ.

### Ấn Bảo Hộ Lò Rèn — Forge Preservation Seal

- Mở sau Grove Sentinel, rèn 100%: 4 scrap + 2 ember_shard + 1 iron_gear + 45 xu. Tối đa 3 ấn chưa gắn trong túi/kho. Chỉ qua công thức, không rơi ở bounty, không bán.
- Lắp tại forge ngoài giao tranh vào một instance vũ khí/trang bị/tool từ Hiếm trở lên có độ bền dương, chưa có charge. Tiêu hao 1 ấn ngay khi lắp. Không thể tháo ấn lấy lại, xếp chồng charge, lắp vào đồ đã hỏng/đã bị hủy.
- Mỗi instance tối đa đúng 1 charge, bất kể nguồn tự nhiên hay gắn ấn. Khi tiến hóa, chuyển charge còn lại; nếu tiến hóa lên Huyền thoại mà chưa có charge chuyển thì mới cấp lõi tự nhiên. Sửa, đổi trang bị, reload, refine, reroll không hồi charge. Lõi bảo hộ của vũ khí Huyền thoại chỉ được khởi tạo đúng một lần trên instance mới hợp lệ.
- Bảo hộ chỉ chặn mất đồ **do wear chạm 0**. Phá hủy ngẫu nhiên khi rèn vẫn xảy ra theo mục 6, làm mất cả charge đã gắn; không hoàn lại ấn. Refine/evolution của đồ hỏng ở 0 bị từ chối trước khi trừ nguyên liệu.
- Khi sử dụng hết charge, đồ còn 0 và phải sửa; không thể dùng tiếp khi hỏng. Sau khi sửa, có thể gắn ấn mới bằng chi phí thực. Đồ vật đã bị phá hủy hoàn toàn không thể sửa, dùng ấn hoặc phục sinh.
- UI luôn hiện độ bền/biểu tượng charge; cảnh báo 20% và 5%, cảnh báo trước vào encounter và hành động sắp chạm 0 nhưng không chặn combat bằng modal. Hiện rõ nguyên nhân mất đồ / tên / rank, không xóa âm thầm. Atomic wear event ID + instance ID, tránh xử lý hai lần. Chết/load/checkpoint không hồi đồ, không hồi charge.

Sửa ở trại/lò ngoài giao tranh 100%, coin = ceil(ceil(thiếu durability/10) × hệ số rarity), scrap = ceil(thiếu/30); hệ số 1/1,2/1,35/1,5/1,75 từ Thường tới Huyền thoại. Chỉ sửa instance đang sở hữu; không sửa nếu thiếu vật liệu, không tự sửa khi nghỉ, không hồi charge. Repair kit +20 được dùng cho đồ giữ lại ở 0 hoặc còn độ bền, không phục hồi đồ đã bị hủy. Save v2.2.0 cũ có instance ở 0 được giữ trạng thái hỏng để migration công bằng, phải sửa trước khi dùng; không biến thành miễn nhiễm vĩnh viễn.

Bình HP, bình năng lượng, bình làm mát, repair kit đều giảm đúng 1 số lượng sau sử dụng hợp lệ, tuân cooldown, giới hạn hồi máu trong combat. Hủy trước commit không mất, không dùng nếu vô hiệu. Repair kit chọn **một** trong hai: hồi 55 HP/xóa burn hoặc sửa +20 durability cho một instance gear/tool/Rune ngoài combat (không dùng cả hai). Vật liệu trừ theo công thức, ấn boss và vật chứng truyện không tiêu hao. Nghỉ trại chỉ hồi pool và cấp bù bình HP cứu trợ bound theo giới hạn cũ; không refill bình thường hay sửa đồ miễn phí.

## 8. Cốt truyện đã duyệt và 3 nhiệm vụ đồng hành

Tài liệu IRONBOUND_Cot_Truyen_Game.docx v2.0 là nguồn canon về Valdren, Đêm Tàn Lửa, Ember Core, thân phận Smith và ba kết thúc; cinematic sử dụng Smith làm nhân vật trung tâm kể cả khi hero khác đang được điều khiển. Trong truyện cả bốn đồng hành; solo một người điều khiển, chỉ đổi nhân vật tại camp, không tự sinh AI party. Cờ chính, 19 scene, bốn boss và Rebirth giữ nguyên. Nhiệm vụ đồng hành có thể hoàn tất bằng bất kỳ hero.

| Quest tùy chọn | Điều kiện bằng chứng / trả nhiệm vụ | Thưởng một lần |
|---|---|---|
| Lời Thề Của Người Gác (Warrior, Ch.II) | Đọc ghi chép relay, dọn nhà kính, nói với lính gác trại; chọn bảo vệ người sống/giữ lời thề theo cách mới | 60 EXP, danh hiệu Lời Thề |
| Món Nợ Trong Tro (Gunner, Ch.III) | Khôi phục trạm làm nguội, nói với thương nhân; chọn chia phần công cho trại/giữ để đi tiếp | 80 EXP, danh hiệu, 15/25 xu |
| Công Thức Không Được Quên (Gadgeteer, Ch.IV) | Sau reveal Smith và có ghi chép thành phố, nghiên cứu tại lò rèn; chọn bảo vệ ký ức/chia sẻ tri thức | 100 EXP, danh hiệu |

Chỉ thưởng khi chọn và commit đúng một lần; những bằng chứng đã thu được vẫn tính, không ép lấy lại vật chứng. Danh hiệu cosmetic, không phải gear; không thêm điều kiện Rebirth. Hội thoại epilogue phản ánh nhiệm vụ đã làm, không đổi ending. Dùng scene, prop và NPC có sẵn; hội thoại mới là dữ liệu text, không cần thêm bản đồ. Tên, nội dung và ID chính xác trong missionSystem.companionQuestCatalog. Các modifier elite/đồ nguyền/thử thách no-hit vẫn là ý tưởng sau, không tự coi đã được xác nhận.

## 9. Hiệu ứng combat: đòn của người chơi, quái và boss

Combat điều khiển trực tiếp trên sàn 2.5D. Mỗi đòn là wind-up → active → recovery. Hitbox/damage từ combat state, VFX không được tự gây thêm damage. Đòn quái có vùng cảnh báo theo hitZone: lane, cone, circle hoặc ring, màu + icon phân biệt blockable/không block được; khóa hướng/vị trí khi đã báo đòn. Sau phát chiêu có khoảng hở phản công. Hiệu ứng không được che vạch né, thêm damage ngầm hoặc đổi hit zone.

| Họ vũ khí | Đòn thường | Đòn phụ / tích lực |
|---|---|---|
| Búa | Vệt búa, tia va chạm | Tích lực cam, sóng nện tròn |
| Kiếm | Vệt chém mỏng | Chém tích lực Rune, parry flash |
| Song súng | Chớp nòng, đường đạn, va chạm | Đạn xuyên áp/di chuyển bắn |
| Bình giả kim | Bình bay, vỡ/splash | Bẫy, vụ nổ một lần, sương mát |
| Cung | Mũi tên bay, vệt gió | Kéo dây, tên tích lực |
| Trượng | Đạn phép bay | Vòng Rune charge, pulse phép lan |

Cao cấp có ánh sáng/vệt riêng theo họ, chỉ cosmetic; không tự tạo sát thương. Các Rune: lửa hình nón + cháy, băng vùng chậm, sét nối đúng mục tiêu, đất vòng khiên; tám kỹ năng lớp có visual riêng, trạng thái buff/debuff hiển thị rõ. Tại Ch.IV Archive Warden bắn tia hồ quang; Final Guardian có nện, quét, **tia Ember**, sóng lửa vòng và hai cú nện theo phase. Ch.II rễ/bào tử; Ch.III hơi nhiệt/đường khoan. 23 chiêu địch có mapping VFX cụ thể bằng attackId. Tia là hitZone lane theo attack hiện có, không tự thêm sát thương theo frame; projectile dùng swept collision, tầm/hit limit hiện có. Tất cả VFX bind theo committed cast/hit/phase/defeat event; lặp render không nhân damage, wear, EXP.

Có sẵn vfx.combat (hammer_impact, dodge_dust, steam_burst), vfx.ember_phase (shockwave, core_fracture); những hiệu ứng còn thiếu có **primitive do engine vẽ** (vòng cảnh báo, tia, vệt đạn, thanh charge, icon, màu và hạt), atlas cũ 16 VFX nhiễu đã được thay bằng atlas mới 16 component + 12 component bổ trợ, rect tách riêng có alpha128 không vượt vạch cắt. Nguồn art chưa phải animation runtime; kiểm tra alpha thấp, anchor, hướng, thời gian và hiệu ứng code trước release. Không invent đường dẫn PNG. Cài giảm flash/rung camera, giữ telegraph trên floor. Cần hoàn thiện VFX chuyên biệt và kiểm thử readability trước phát hành. Xem visualBindings.combatPresentation trong JSON.

## 10. Nghiệm thu cho Codex

- Load file đúng version, validate schema IDs/quest flags/path. Không giả định đồng bộ art pending. Xử lý 77 item, 31 recipe, 21 effect chung, 8 class ability, 9 perk, 19 scene mission + 3 companion quest, 9 enemy profile, 5 bounty, 20 level.
- Unit test XP/level (529 < Lv.5, 530 = Lv.5, 7505 = cap), nhiều level một transaction, perk point once; cổng kiểm tra flag AND level, luôn có bounty/safe return nếu thiếu.
- Main/optional không đánh đồng: clear căn phòng, unlock prop, nhiệm vụ bí mật, log UI có feedback, first-clear grant chỉ một lần; bấm/reload/death không trùng.
- Check mỗi lớp chọn/đổi tại camp, equipment riêng, pool/cooldown không reset, solo clear được đủ boss; Smith twist nguyên vẹn. Không claim co-op network đã có.
- Cùng input/seed và attemptId chỉ xử lý một roll, kể cả reload/death. Kiểm tra explicit success/fail-safe/fail-destroy/pity; destruction xóa gear đúng ID và rank, trả Rune một lần; rescue vũ khí khởi đầu một lần khi thật sự mất hết; rareDrop không duplicate; evolve/rebuild được bằng nguyên liệu có thể kiếm lại. Kiểm tra đúng 3 kết quả RNG, tổng basis points 10000; nguy cơ hủy cao nhất 0,20% mỗi lượt. Kiểm tra ấn boss, tier và trần rank chặn trước khi trừ nguyên liệu, và cả 6 họ có thể tiến hóa đủ 4 tier.
- Test độ bền: primary nhiều hit chỉ một attack count, cả miss đã commit vẫn hao; hit immunity/DoT không gây wear trùng; tool/Rune hao đúng điều kiện; bình tiêu hao đúng một lần, hủy trước commit không trừ; 20%/5% đúng threshold, 0 không bảo hộ xóa đúng instance, 0 có bảo hộ giữ instance và tiêu hao 1 charge, Rune giữ ở 0, không xử lý wear trùng, không phục hồi charge khi sửa hoặc reload; kiểm tra ấn chỉ gắn khi đúng boss/kind/rarity/còn độ bền; ấn không bảo vệ rèn RNG; chỉ sửa đúng gear còn sở hữu và đúng giá; equip/save không làm mới; player base không bị giảm theo durability.
- Test 4 lớp rèn riêng, hai vũ khí quốc dân chọn được với cả 4 lớp; gear chung base stat luôn có hiệu lực khi còn độ bền, thuộc tính ẩn chỉ khám phá/kích hoạt đúng school; đổi lớp/gear không nhân vật phẩm. Kiểm tra action dispatch và kỹ năng lớp không tương thích bị khóa có lý do. Boss cuối cấp ấn một lần, +5 dùng được tại menu camp/replay sau ending đã chọn; không thay đổi ending.
- Combat: guard 70% mitigation gốc, stamina exhaustion, heavy charge, dodge i-frame, parry timing, telegraph and safe gap, hồi máu đúng giới hạn, không proc đệ quy/hit delay lỗi. Rune Fire 20 Ember, CD8s trước giảm hồi chiêu. Boss phase final 100–66/66–33/≤33. Kiểm tra cả 4 lớp ở mức tối thiểu và mạnh, có thể thắng nhờ phản xạ, không đứng yên spam.
- Replay Hầm đúng cấp clear 212 EXP, 10 xu, 1 scrap thường; nếu Lv.13: 42 EXP, 1 xu, 0 scrap. Gear roll đúng một lần, rarity loại trừ nhau, gate boss; kiểm tra xác suất bằng mô phỏng và no quest/Rune/boss reward repeat. Failed bounty 0 XP/loot, consumable đã mất.
- Kỹ năng ẩn, UI tooltip Việt/Anh, rarity/affix/rank/durability, odds forge và pity phải hiển thị rõ; pending VFX có dev fallback, release cần đủ runtime asset. Dữ liệu save migration giữ nguyên story flags, level threshold, physical inventory. 
- Kiểm thử 3 companion quest chọn/claim một lần, không reset khi đổi lớp, không chặn Rebirth; epilogue và 6 mô tả lore Huyền thoại đúng thời điểm. Test VFX 6 họ vũ khí, 8 class abilities, 23 enemy attacks; tia/đạn/sóng lửa không nhân damage theo frame, warning/hitZone đúng thời gian, reduced flashes.
- MVP web chỉ tải chapter profile phù hợp; full desktop đủ 4 class và 5 chapter mới gọi full. Đo trải nghiệm và sửa lỗi theo playtest thực tế thay vì cam kết thời lượng.

**Không có mã nguồn game trong gói này.** JSON là đặc tả để Codex triển khai; ba atlas core mới của ba lớp vẫn là source art, chưa phải runtime atlas đã kiểm thử, 26 icon đã vẽ/bind, 32 pose cung/trượng, 4 portrait và 28 VFX component đã vẽ/mapped; còn kiểm thử chuẩn hóa/animation, pose di chuyển/phòng thủ với vũ khí chung và runtime. Menu chơi lại sau ending là thiết kế bổ sung, chưa có mã nguồn. Các tỉ lệ, giá ấn bảo hộ và thông số độ bền cần playtest.


## 11. Tử trận, checkpoint và hồi sinh (bổ sung r1)

- HP về 0 sau khi xử lý damage/ward/hit hợp lệ: khóa input, commit tử trận một lần, animation gục ngã, màn hình **BẠN ĐÃ TỬ TRẬN**. Trừ `floor(vàng × 10%)` một lần (127 → 115, 9 → 9), không mất EXP/Lv, điểm, vật phẩm nhiệm vụ hay món chưa bị hủy. 10% là chỉ số đề xuất cần playtest. Không có roll phá hủy chỉ vì chết. Bình đã uống, wear, ward đã tiêu và instance đã hủy không hoàn lại.
- Checkpoint lưu khi vào trại hoặc hoàn tất vùng an toàn/mở lối trở về; trước boss lưu ngoài trận, không lưu giữa phase. Hồi sinh tại checkpoint an toàn cuối đã commit; nếu không hợp lệ về Trại Tro Tàn. HP, stamina, Ember hồi theo max hiện tại, heat về 0, xóa hiệu ứng tạm theo encounter; không làm mới cooldown/charge/counter đã lưu. Không sinh bình thuốc ở checkpoint; trại giữ chính sách dự trữ không bán được đã có.
- Boss chưa chết: đầy HP, phase 1, reset đòn/trap cục bộ. Boss đã commit chết giữ nguyên, vật phẩm nhiệm vụ chưa nhặt phải còn nhặt được. Quái chưa hoàn tất phòng có thể xuất hiện lại, nhưng mỗi spawn ID đã nhận EXP/loot không thưởng lần hai; phòng/quest đã clear không reset. Chết trong bounty kết thúc lượt thất bại, không EXP/loot/roll rare, về trại và nhận lượt mới thủ công. Bỏ trận hợp lệ không phạt vàng, vẫn mất đồ đã dùng/wear; không cho dịch chuyển thoát trong lúc xử lý đòn chí tử.
- UI báo nguyên nhân chết, số vàng mất, trang bị vỡ/hủy/ward đã mất, bình còn lại, nơi về. Nút **Hồi sinh tại checkpoint**, **Về Trại Tro Tàn**, **Lưu và thoát**. Save/load giữ pendingDeath và ledger; mở lại menu không trừ tiền lần nữa hay trở về trước lúc chết. Mỗi lifeSequence/deathEventId chỉ commit một lần. Co-op hồi sinh đồng đội để thiết kế riêng sau, không tự thêm vào solo.
- Nghiệm thu: ví 127/9/0; chết boss phase 2/3; boss đã chết chưa nhặt quest; chết/hủy bounty; chết sau khi vỡ gear/ward; reload và bấm hồi sinh hai lần; cả bốn lớp hồi pool đúng max và xuất hiện ở sàn an toàn.


## 12. Tiến độ vẽ 3 hero — source atlas core (r1)

Đã vẽ 3 atlas PNG RGBA 1448×1086, mỗi atlas 4×4 khung: **idle, run, primary attack, defeat**, 16 pose/lớp, tổng 48 pose. Lưu đúng thư mục Runebound Warrior, Rogue Gunner, Gadgeteer Alchemist. JSON có `heroRoster.heroDefinitions[*].coreActionSourceAtlas` ghi đường dẫn, SHA-256, rectPx từng pose và vùng alpha128. Đây là ảnh nguồn, chưa phải runtime atlas: cần chuẩn hóa pixel/scale, chân trụ anchorPx, frame contact/hitbox và cleanup alpha. Đặc biệt Warrior có vệt alpha rìa và lưỡi kiếm vượt grid chuẩn, dùng rectPx tách x=1117 riêng hàng attack, không chia cứng 4×4. Còn thiếu secondary, guard/parry, dodge, hurt, kỹ năng riêng, reload/trap, cung/trượng và chân dung; không bật hero production nếu chưa hoàn tất nghiệm thu. Không thay thế ảnh nguồn cũ hay atlas Smith.

## 13. Art direction thống nhất — Valdren / Dark Forge UI (r2; VFX cập nhật r3)

**Chuẩn duy nhất:** Dark fantasy Gothic công nghiệp, pixel art 2.5D; thế giới sắt đen, đá cũ, đồng oxy hóa, Ember hổ phách, Rune cyan. Tất cả nhân vật, quái, vũ khí, map, icon, VFX, menu, HUD, thoại phải chung chất liệu, tỷ lệ và ánh sáng. Không dùng UI neon hiện đại, game mobile bóng bẩy hoặc hiệu ứng rực phủ kín sàn. Tông tối có điểm sáng; không làm chìm người chơi/telegraph.

| Khu | Ánh sáng / chất liệu | Âm thanh dự kiến |
|---|---|---|
| Trại Tro Tàn | Than tro, đồng cũ, lửa đèn ấm giữa bóng lạnh | Gió, lò nhỏ, tiếng búa xa |
| Ngục Sắt | Đá ẩm, xích và đồng cũ, đuốc | Xích, giọt nước, máy nghiến |
| Rừng Câm | Rêu tối, xanh verdigris, đường ống và phế tích | Lá/rễ, bào tử, ống creak |
| Mỏ Lò Nhiệt | Đen basalt, rỉ sắt, hơi nhiệt và Ember | Van, hơi nén, nhịp máy |
| Thành phố chết / kho ký ức | Slate xanh, Rune cyan, đồng bạc màu | Điện rền nhẹ, đồng hồ cũ |
| Lò Rèn Cuối Cùng | Obsidian, đồng, lõi Ember nóng cục bộ | Lò vang trầm, xung kim loại |

**UI:** nền #11151B / panel #20252D, viền đồng #B88A53; chữ ngà #F0E3CC; HP đỏ, stamina vàng, Ember cyan. UI nhất quán tất cả map, không tint theo biome. Nền menu forge không chữ, panel art rìa kim loại, nút normal/focus/danger, ô túi đồ normal/selected/locked/danger, 3 khung meter rỗng. Text/number/meter fill render bằng code; font hỗ trợ dấu tiếng Việt, focus rõ, độ tương phản, không dùng màu làm tín hiệu duy nhất. 640×360 logical, text chính tối thiểu 12px logical; test 2x. Mọi nút phải hoạt động và có feedback.

**Màn hình:** menu chính/nạp save, chọn nhân vật, HUD, túi đồ & chỉ số, rèn/repair, cây kỹ năng, nhiệm vụ/map, tử trận, thoại/cinematic, pause/settings. UI rèn hiển thị tỷ lệ thành công/thất bại an toàn/phá hủy, pity, cost và xác nhận mất đồ; màn tử trận đúng deathSystem. Khung UI mới 12 component source, rectPx đo riêng, không cắt lưới đều; cần kiểm tra nine-slice, insets, meter fill và focus. Nền menu mới 1672×941 dùng cover 16:9, trái dành chỗ title và menu code.

**Tiến độ ảnh:** hai atlas icon mới (26 item + 2 status), nền menu lò rèn, atlas 12 UI component, atlas phác thảo 16 VFX component. VFX phác thảo cũ đã SUPERSEDED ở r3; 16 component combat mới và 12 component hỗ trợ thay thế theo source rectPx. Engine marker/primitive và VFX đã xác nhận vẫn là authoritative; không tuyên bố 28 component là animation hoàn chỉnh. Vũ khí hiếm phát sáng chỉ cosmetic, không tăng damage ngoài data. Chưa có file âm thanh chính thức: dùng một chủ đề nhạc gốc minor mode biến tấu theo chương, âm môi trường và SFX theo bảng; boss cues nghe được nhưng cảnh báo hình ảnh là bắt buộc; volume tách bus. Chỉ dùng audio gốc/có quyền.

**Điều kiện nghiệm thu:** đối chiếu `artDirection`, `newAssets`, `visualBindings.combatPresentation.vfxComponentSourceAtlas`; check tất cả đường dẫn/hash, thử 26 icon ở 32px, toàn bộ menu có chữ tiếng Việt không cắt, kiểm tra 4 nhân vật không chìm trên mọi biome và hiệu ứng không che marker. Không mở rộng cốt truyện, số chương, vật phẩm, cấp, hay chỉ số vì đổi thẩm mỹ.

## 14. Animation + portrait + VFX bổ sung (r3)

**Đã vẽ:** 3 atlas 20 pose (Warrior/Gunner/Gadgeteer) = 60 pose bổ sung. Hàng: secondary, guard/parry, dodge, hurt/utility (Gunner reload; Gadgeteer trap), hai skill lớp. Gắn theo ID đúng trong `heroRoster.heroDefinitions[*].specialActionSourceAtlas`. Core 16 pose cũ giữ nguyên. 2 atlas shared bow/staff chứa 32 pose (mỗi hero 4 cung + 4 trượng: ready, draw/charge, release/cast, recover). 4 chân dung chọn lớp được bind theo hero ID tại `artDirection.ui.heroPortraitAtlas`. Không lộ twist Smith, không thêm lớp.

**Chuẩn hóa:** 8 file mới có SHA-256, kích thước, rectPx vùng cắt thực tế, bounds alpha128. Ranh giới đã chọn không có pixel alpha ≥128 cắt qua. Với pose hero, `anchorSourceCandidatePx` lấy theo vùng chân thấp, chỉ là gợi ý; kiểm tra thực tế tránh vũ khí/cape gây lệch pivot. Scale thống nhất chiều cao nhân vật/foot anchor theo Smith, logical 64px base / 80px hoặc vùng render rộng hơn cho đòn dài, không scale theo từng chiều cao pose gục/né (gây giật). Cần xác nhận ảnh chuyển động, contact frame, hướng mirror, foot anchor, collider. Không cắt đều lưới. Shared attack pose đã có; chuyển động/phòng thủ/tử trận với cung/trượng phải render đúng vũ khí — không dùng animation có súng/kiếm/búa cũ xuất hiện nhầm; cần pose tương thích hoặc layered weapon.

**VFX:** atlas combat cũ bị alpha haze được đánh dấu superseded, không bind trực tiếp. Atlas combat mới có 16 component: chém, parry, chớp nòng, tracer, tên, bolt phép, splash, mine, lửa, băng, sét, khiên, bào tử, rễ, xích, tia Ember. Atlas bổ trợ 12 component: vệt tích búa, Rune charge, reload smoke, charged arrow trail, flask projectile, cooling mist, magic pulse, trap deploy, level-up, repair spark, forge success, phá hủy trang bị. Source mapping `visualBindings.combatPresentation.vfxSourceAtlases`, các `sourceComponents` theo trường hợp. Kiểm tra alpha thấp còn sót, hướng từng effect, placement/scale, chỉ render khi event hợp lệ; engine xử lý marker đúng hitZone, hit/collision/phase, không tạo damage hoặc bất tử từ ảnh. 28 component tĩnh, chưa phải 28 animation frame sequence. Level-up/rèn/sửa/phá chỉ hiện từ transaction xác nhận, không chạy giả.

**Trạng thái:** đã có nguồn hình cho toàn bộ 4 hero, 6 họ vũ khí, 26 icon bổ sung, UI Dark Forge, 4 portrait, 28 VFX component. Cần chuẩn hóa runtime sprite/anchor, chuyển động phòng thủ cung/trượng, hiệu ứng động và test, cùng âm thanh gốc (chưa tạo file). Cốt truyện, 77 item, 31 recipe, level, rủi ro rèn/độ bền, tử trận và 23 attackId giữ nguyên.


## 15. Runtime art và gói âm thanh nguyên gốc (r4)

**Tải IRONBOUND_Runtime_Art_Audio_R4.zip từ thư mục dự án, giải nén vào gốc asset.** Đây là gói bổ sung, không ghi đè source cũ, không thay thế chuỗi manifest chapter/cinematic. Đọc runtime/Runtime_Art_Manifest.json và audio/Audio_Manifest.json sau các manifest chính. Không tự đổi tên đường dẫn hay lưới.

- **64 pose nguồn mới** (4 hero × 2 vũ khí chung × 8 pose): mỗi school có 4 frame chạy, 1 guard, 1 dodge, 1 hurt, 1 defeat. Hai vũ khí dùng đúng hình cung/trượng, không hiện vũ khí lớp cũ. Idle/attack/charge lấy nguồn r3 tương ứng; parry nếu cơ chế hiện có cho phép dùng guard pose + spark. Các pose đơn được giữ theo combat state, không coi là animation 4 frame. Cần polish chuyển động sau khi test.
- **204 frame runtime preview**: native 3 hero × 36 + 4 hero × 2 school × 12 = 204; Smith dùng búa vẫn giữ atlas MVP. Mỗi ô 128×128 logical, body đứng xấp xỉ 48px, anchor [64,94], nearest, flip quanh anchor; không kéo body thành 128px. Dùng đúng rectPx, scale cố định theo group nguồn, không scale lại mỗi pose. Bảng rect, hash, bounds alpha128 và source path có thực; kiểm tra không cắt vào biên ô và đã xem contact sheet trên nền tối. Chân trụ/socket vũ khí, độ trượt chân, đồng nhất silhouette với Smith, timing active/recovery cần QA trong engine.
- **28 PNG VFX** được tách riêng từ hai atlas r3. ID giữ nguyên và có đường dẫn runtime cụ thể trong combatPresentation. Chúng là component tĩnh; engine vẽ telegraph và điều khiển animation/particles theo event đã commit; không tính damage theo pixel hay frame.
- **45 âm thanh gốc dạng prototype**: 7 music OGG (6 biến tấu chủ đề D minor cho sáu khu, 1 boss), 6 ambience OGG, 32 effect WAV. SFX gồm từng họ vũ khí, đỡ/parry, né, trúng đòn, chết, nhặt đồ, rare drop, lên cấp, rèn thành công/thất bại an toàn/phá hủy, độ bền, sửa, quest, boss cue, bốn Rune, UI và hồi máu/checkpoint. Dữ liệu tổng hợp DSP nguyên gốc, không dùng nhạc/samples ngoài. OGG đã giải mã kiểm tra đúng số mẫu loop; âm lượng bus đề xuất, cần nghe thử trong game. Tách music/ambience/SFX/telegraph/UI, crossfade 1s, boss duck ambient, không tắt cảnh báo hình ảnh.
- Mapping audio theo 6 school, 8 class ability và 23 attackId đúng với hệ thống combat; event adapter không tạo cơ chế mới. Không play âm mỗi render frame; mỗi event có ID một lần. Rèn/phá/XP/quest chỉ phát khi transaction xác nhận; lỗi an toàn khác âm hủy đồ.
- QA còn lại: chơi thử đủ 4 hero và mọi trường hợp school hợp lệ, kiểm tra native Smith và 8 cặp hero/shared school, boss warning/beam, collider, UI 640×360, âm balance, hiệu suất, save/reload và các bài test kinh tế/luyện cấp. Không gọi asset preview là game hoàn chỉnh. Giữ nguyên dữ liệu 77 item, 31 recipe, 20 Lv, tử trận, độ bền, xác suất rèn, cổng boss, cốt truyện và các ending.

