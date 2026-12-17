# IRONBOUND: Echoes of the Last Forge
## Campaign, combat và cinematic — canon v2.0, gameplay v2.4.0

Bổ sung cho IRONBOUND_Cot_Truyen_Game.docx v2.0 đã được chủ dự án duyệt. Nạp IRONBOUND_Item_Progression_Manifest.json v2.4.0 để triển khai gameplay; chỉ số cần playtest. Tên file 80min được giữ để không gãy đường dẫn cũ, **không còn yêu cầu thời lượng 80 phút**. Không dùng phút chơi làm mục tiêu hoặc ép tăng máu địch.

### 1. Tiến trình chiến dịch

| Phân đoạn | Điều kiện / nhiệm vụ | Tiến triển |
|---|---|---|
| Intro + Trại Tro Tàn | Chọn hero, thức tỉnh Smith, tutorial, nhận quest | Level 1, Thường/Không phổ biến, +1 |
| I — Hầm ngục | Chìa khóa, bẫy, Jailer + Mảnh Tàn Lửa | Hiếm, +2, Rune, bounty Hầm; Ch.II cần Lv.5 |
| II — Rừng | Relay, nhà kính phụ, Grove + tọa độ | Sử thi, +3, Ấn Bảo Hộ, bounty Rừng; Ch.III cần Lv.9 |
| III — Mỏ | Quặng, van áp, trạm làm nguội phụ, Overseer + chìa | Huyền thoại, +4, bounty Mỏ; Ch.IV cần Lv.13 |
| IV — Thành phố | Archive Warden tinh anh, trạm ký ức, reveal Smith | Bounty Kho, Ký Ức Valdren; Ch.V cần Lv.16 |
| V — Lò cuối | Relay phòng thủ; trận cuối cần Lv.18; Guardian 3 phase | Ấn cuối, +5, chọn Destroy/Restore/Rebirth |
| Sau ending | Menu trại/bounty tùy chọn, giữ ending | Luyện cấp tới Lv.20, farm đã mở, +5; không reset quest |

Mỗi chương có phòng chiến đấu, giải cơ chế, khám phá và lý do trở về trại. 19 scene canon, 3 nhiệm vụ đồng hành tùy chọn (Warrior ở Rừng, Gunner ở Mỏ, Gadgeteer sau reveal), 5 bounty quay lại. Không bắt buộc nhiệm vụ đồng hành cho ending. Cày cấp bắt buộc tới các ngưỡng, XP và gear tăng song song; bounty giảm thưởng khi vượt cấp, không lặp thưởng boss/quest/Rune, đồ hiếm chỉ từ roll cực thấp phù hợp boss. Save giữ XP, wear, đồ đã phá hủy/tiêu hao, cờ truyện; không reset RNG hoặc đồ bằng chết/reload. Không ấn định thời lượng campaign; kiểm tra chất lượng, độ khó công bằng và độ rõ nhiệm vụ.

### 2. Kịch bản cinematic

| ID | Trigger | Thời lượng mục tiêu | Hình ảnh và âm thanh | Kết quả |
|---|---|---:|---|---|
| intro_fall | New Game | 75–120s | Valdren vận hành, lò rèn mất ổn định, tro bụi và đèn tắt; phối cảnh rộng, cận búa và dấu ấn, tiếng máy dừng; không lộ mặt người thợ cũ | chuyển hub |
| awakening | vào hub lần đầu | 25–40s | Smith tỉnh dưới mái che, người thợ trưởng và lính gác tiếp cận | tutorial, mục tiêu lấy mảnh nhiệt |
| memory_1 | Mechanical Jailer defeated | 25–40s | Cửa xưởng khép lại để bảo vệ người sống sót, hình ảnh đứt đoạn | mảnh ký ức 1; khảm Rune |
| forest_relay | Grove Sentinel defeated | 30–45s | Trạm cổ chiếu những dấu vết ký ức xen cùng năng lượng | manh mối lõi và điểm đến |
| mine_record | Furnace Overseer defeated | 35–50s | Kỹ sư vận hành lò mỏ, hiện tượng lưu giữ ký ức; không tiết lộ danh tính Smith | chứng cứ và khóa dẫn năng lượng |
| city_revelation | hoàn tất trạm ký ức Ch.IV | 60–90s | Khuôn mặt Smith phản chiếu cơ khí; người thợ nguyên bản để lại ký ức, Smith nhận ra bản thân là cá thể mới | smith_identity_revealed |
| guardian_dialogue | vào phòng boss cuối | 20–35s | Người gác đề nghị duy trì mệnh lệnh cũ; Smith chất vấn việc xem ký ức như nhiên liệu | trận cuối |
| core_choice | boss cuối bị hạ | 15–25s | Cận Ember Core, nhìn lại hậu quả của từng lựa chọn | menu Destroy/Restore/Rebirth |
| ending_destroy | chọn Destroy | 60–120s | Lõi tắt, công trình dừng; trại thắp lửa tự tạo; tự do và mất mát | credits |
| ending_restore | chọn Restore | 60–120s | Lò được sửa, trại sáng lên; Smith trở thành người giữ lò có trách nhiệm | credits |
| ending_rebirth | chọn Rebirth khi đủ chứng cứ | 60–120s | Ký ức được giải phóng, lửa mới không hi sinh ý thức; Smith hướng về tương lai | credits |

Chỉ phát một outro mỗi lượt chơi. Khi nhân vật khác đang điều khiển, đoạn truyện vẫn tập trung vào Smith đi cùng đoàn; hội thoại companion tùy chọn dùng text tại trại (sau đúng mốc). Không tạo thêm cinematic bắt buộc.  Điều kiện Rebirth giữ đồng nhất với manifest sau khi hoàn thiện Ch. V; không tự động cho lựa chọn khi thiếu lore.

### 3. Combat và progression

- Hành động: di chuyển X/Y trên sàn, combo búa nhẹ 3 nhịp, heavy charge, dash/né (i-frame ngắn), đỡ/phản công, Rune active và hồi năng lượng; hướng đánh trái/phải, phân biệt hình vẽ và hitbox.
- AI: rõ startup, active, recovery; đòn mạnh có telegraph nhìn được; không dùng lượng HP quá lớn để kéo dài.
- Ch. I: tập né cú nện và phản công; Ch. II: quái lao nhanh, vùng rễ; Ch. III: nhiệt, bẫy hơi, áo giáp; Ch. IV: né đòn vùng, vô hiệu hóa relay; Ch. V: phối hợp đủ cơ chế, boss 3 phase (ngưỡng HP đề xuất 100–66%, 66–33%, dưới 33%).
- Level và cờ truyện là cổng bắt buộc; gear rèn bằng boss seal và công thức (6 họ vũ khí, 4 lớp, 77 item, 31 recipe). Rèn có 3 kết quả, từ +3 có nguy cơ phá hủy rất thấp. Wear 0 mất đồ nếu không bảo hộ; Rune độc nhất giữ lại ở trạng thái hỏng. Chi tiết và xác suất tại Progression Manifest v2.4.0.
- Mỗi chiêu player/địch có telegraph, active/recovery, VFX ràng buộc attackId; 6 họ có vệt/đạn/bình/tên/phép riêng, 8 skill lớp, 23 chiêu địch (Archive Warden tia hồ quang, Guardian tia Ember, sóng vòng). Dùng visualBindings.combatPresentation; VFX không gây damage độc lập. Thiếu art thì dùng primitive báo vùng đúng hitZone trong dev và làm asset chuyên biệt trước release.
- Số enemy spawn, chỉ số damage, stamina, cooldown và hitbox cần được chỉnh trong engine qua playtest; asset manifest là dữ liệu khởi điểm.

### 4. Phương án sản xuất cinematic

**Kết hợp hai dạng:** video dựng sẵn cho intro, cú twist và outro (có thể 720p hoặc 1080p); cinematic trong engine cho hội thoại trước/sau boss và hồi tưởng ngắn. Các đoạn trong engine dùng ảnh keyframe, layer parallax, VFX, camera, subtitle, âm thanh và timeline JSON; không bắt buộc dựng MP4 cho mọi đoạn. Các ảnh keyframe cần vẽ mới khi chưa có asset phù hợp, không tạo trùng.

- Video: MP4 (H.264 + AAC) làm bản tương thích rộng; WebM nếu cần bản web nhỏ hơn. Dùng pixel-art scale nearest-neighbor, giữ tỷ lệ 16:9, 24–30 fps cho camera và chuyển cảnh; animation sprite theo nhịp pixel thích hợp. Có subtitle tiếng Việt, tùy chọn tiếng Anh, bỏ qua, replay trong menu.
- Audio: **không lồng tiếng nhân vật/narration** (đã chốt với chủ dự án). Thoại và lời kể hiển thị bằng phụ đề ở dưới cinematic và hộp thoại có chân dung NPC. Nhạc chủ đề, hub, năm biome, boss cuối và ba biến thể ending; ambience lửa, gió, rừng, tiếng máy; SFX bước chân, búa, né, parry, Rune, tương tác, UI. Chỉ dùng sáng tác gốc hoặc tài nguyên có quyền dùng.
- Cài đặt âm lượng riêng: Master, Music, Ambience, SFX; phụ đề tiếng Việt bật mặc định (tiếng Anh tùy chọn khi có bản dịch); tốc độ chữ, chuyển thoại thủ công hoặc tự động, skip/replay cinematic. Không yêu cầu hệ thống voice recording, TTS hoặc lip-sync.
- Tích hợp audio: dùng sự kiện trạng thái và animation contact frame để phát đúng hiệu ứng; loop và crossfade cho nhạc/ambience; giảm nhạc khi cinematic để hiệu ứng nổi bật. Lưu cue ID riêng, chỉ đăng ký đường dẫn file sau khi asset âm thanh thật sự có sẵn.
- Art source: giữ source chất lượng cao tách khỏi runtime. Runtime atlas PNG alpha, video/audio có nén; không upsCALE chỉ để tăng kích thước.
- Chia bản phát hành: Web Demo gồm intro rút gọn, Trại Tro Tàn và Ch. I, kết thúc với teaser Ember Core và liên kết tải bản đầy đủ; Desktop Full Game gồm 5 chương, 4 lớp đầy đủ, cinematic và 3 outro, chơi offline; dung lượng đo theo runtime asset thực, không cam kết thời lượng. Web chỉ tải các asset demo; không đóng gói Ch. II–V. Desktop có asset riêng theo chapter; không đóng gói source tạo hình nếu không cần lúc chạy.
- Phân nhánh lựa chọn: engine lưu ending ID, trạng thái lore và unlock; dùng một source cho logic, media chỉ là hình ảnh.
- Kiến trúc đề xuất (cần kiểm thử export sớm): một core gameplay Java dùng chung cho desktop full và web demo; thử engine Java đa nền tảng như libGDX và website React để giới thiệu, nhúng demo, tải bản desktop. Profile build demo/full chọn manifest và media phù hợp. Save offline là ưu tiên; backend Java/API chỉ khi cần tài khoản hoặc cloud save. Nginx/CDN là tùy chọn cho hosting/đường dẫn tải, không bắt buộc khi prototype. Nếu web target không tương thích với hệ thống video/Java đã chọn, chọn phương án thay thế sớm thay vì viết lại toàn bộ game sau này.

### 5. Thứ tự thực hiện

1. Hoàn tất asset Ch. V: core 4 trạng thái, final guardian, 3 ending still, manifest Ch. V.
2. Chốt room flow và script theo chapter; bảo đảm không trùng các PNG đã có.
3. Cinematic: intro 3–5 keyframe, cảnh thức tỉnh, hồi tưởng còn thiếu, cú twist, 3 ending; tách nhân vật/foreground nếu cần parallax.
4. Hoàn thiện animation/timing, nhạc/SFX, phụ đề và timeline; dựng video chỉ cho các đoạn nổi bật; kiểm thử skip/replay và hiển thị trên web.
5. Prototype MVP hub + Ch. I, đo thời lượng và cảm giác chiến đấu; xuất Web Demo và desktop thử ngay từ đầu. Sau đó mở rộng Desktop Full Game Ch. II–V, playtest cả ba kết thúc.
6. Tối ưu cảm giác chơi, nhiệm vụ, độ khó, kinh tế, VFX, khả năng hiểu telegraph, tỉ lệ rơi và khả năng hồi phục sau mất đồ. Không đặt mục tiêu số phút.

### 6. Chuẩn bàn giao cho Codex

Đọc IRONBOUND_Asset_Index.json, các manifest base/chapter I–V, Cinematic rồi Progression v2.4.0 (không đoán tên file; Progression là supplement gameplay, không tăng số scene asset). Asset bổ sung cinematic có manifest riêng khi được tạo: id, chapter, trigger, image/video/audio path, subtitle cues, duration, nextScene, skippable, ending condition. Mọi path phải tương đối từ root dự án, đúng chữ hoa thường, không tạo asset trùng và không đưa source nặng vào runtime.

Trạng thái cập nhật: bộ art chính của 5 chương; final guardian 12 frame; hiệu ứng Ember phase; 3 ending still 1280x720; 3 intro still; 4 memory/guardian keyframe, Ch. IV dùng lại ảnh memory reveal; Smith guard/parry/heavy 12 frame. Tổng 72 asset PNG trong manifest, 19 cảnh và 7 timeline cinematic. Phòng bí mật Ch. I có nền riêng; Ch. II thêm nhà kính phụ, Ch. III thêm trạm làm nguội phụ. Đây vẫn là hình tĩnh có phụ đề/camera dự kiến, chưa có video dựng hoàn chỉnh, audio hoặc game đã kiểm thử (không làm lồng tiếng theo định hướng đã chốt). Còn cần mở rộng các phòng thám hiểm, Rune cast/combo, chân dung NPC, UI và playtest.
