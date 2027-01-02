# Công việc

## Foundation

- [x] Kiểm tra module, công cụ, DOCX và tài nguyên gốc.
- [x] So SHA-256, kích thước, mode ảnh và alpha.
- [x] Sắp xếp asset runtime theo nhóm và giữ tư liệu gốc.
- [x] Tạo bộ tài liệu dự án bằng tiếng Việt.
- [x] Thêm entry point web tĩnh và đóng gói tài nguyên desktop.
- [x] Build `:html:standalone` và `:lwjgl3:installDist` thành công bằng JDK 26.0.1.
- [x] Chrome render bản tĩnh trên cổng 8091 và xác nhận Smith đi sang phải, đi lên qua phím D và W.
- [x] Launcher LWJGL3 dùng asset đóng gói. Smoke test cửa sổ ẩn kiểm tra pixel nhân vật đổi vị trí sau input D và W.
- JDK 26 phát cảnh báo phản xạ từ GWT và cảnh báo JNI từ LWJGL3 3.3.3. Hai smoke test đã chạy qua.

## Sau Foundation

- [x] Giải nén bộ R4 vào cây nguồn riêng, kiểm tra đường dẫn và hash có khai báo.
- [x] Triển khai bản đồ Trại Tro Tàn và lối vào Hầm ngục từ manifest. Kiểm tra di chuyển, né, footbox, giao nhiệm vụ và chuyển cảnh bằng LWJGL3.
- [x] Build lại `:html:standalone` và `:lwjgl3:installDist` bằng Gradle đặt cache trong dự án.
- [x] Kiểm tra render và thao tác Trại Tro Tàn trên Chrome. Xem [kiểm thử](TESTING.md).
- [x] Đọc cấu hình thể lực và né từ manifest MVP, hiển thị thể lực trong HUD khám phá, kiểm tra các mốc né bằng smoke test.
- [x] Kiểm tra mô phỏng đủ ba đợt F2 gồm tấn công, nhặt vàng/bình, mở cổng, thắng, thua và chơi lại.
- [x] Nối đòn thường, tích lực, đỡ, phản đòn và cửa sổ né của Smith với sát thương thực ở lối vào.
- [x] Tách F2 vào Developer Mode, thay menu thử nghiệm bằng nền Dark Forge, chỉ định một entry point Desktop.
- [x] Nối EXP của ba chuột với bảng cấp R4 và khóa thưởng lặp trong cùng phiên.
- [ ] Tích hợp cấp 3/7 với hai kỹ năng Smith, sau đó mở rộng các lớp và họ vũ khí.
- [ ] Chọn định dạng Tiled và thử map layer trên GWT/LWJGL3.
- [ ] Hoàn thiện các tương tác Trại Tro Tàn gồm lò rèn, thương nhân, kho và hội thoại NPC.
- [ ] Xây Chương I theo sơ đồ phòng, đặt bẫy, kho báu, boss và lối bí mật.
- [ ] Bổ sung animation quái, đòn đặc biệt và các phím tương tác, túi đồ, bản đồ, nhật ký, tạm dừng theo giai đoạn.
- [ ] Chuẩn bị tài nguyên thật theo đặc tả trong [ASSETS_GUIDE.md](ASSETS_GUIDE.md).

Công nghệ backend và deployment theo [ROADMAP.md](ROADMAP.md).

## Tích hợp R5.1.0

- [x] Kiểm tra bốn PART, áp dụng DOCS_UPDATE_01 và chạy verifier UTF-8 cho 284 checksum.
- [x] Nối tài nguyên R5 cho menu, Trại Tro Tàn và lối vào Hầm ngục. Ghi nhận ảnh chụp và đối chiếu ba concept được duyệt.
- [x] Đi qua tuyến Chương I–V bằng smoke Desktop với HP địch và XP có kiểm soát. Kiểm tra nhánh phụ, hậu truyện Tái sinh, credits và Continue.
- [ ] Kiểm thử đầy đủ thiết lập, cinematic, chọn lớp và tutorial theo [tiến độ R5](PROGRESS_R5.md).
- [ ] Hoàn thiện chuỗi nhiệm vụ, combat, RPG và đóng gói Windows theo [tiến độ R5](PROGRESS_R5.md).

## Platformer R5.2.1

- [x] Sao lưu bản lưu, bản Windows và các sửa đổi cục bộ. Kiểm tra hai gói tài nguyên và đối chiếu hợp đồng.
- [x] Dựng phòng thử ở lối vào Hầm, build Web/Desktop, thử 12 tổ hợp lớp/vũ khí và lưu replay cho bốn lớp.
- [x] Gỡ đường New Game trỏ vào asset R4 trong bản thử. Dựng Trại platformer, tinh chỉnh Trại và Hầm, kiểm toán kiến trúc và lọc JAR phát hành Windows.
- [ ] Nghiệm thu di chuyển, animation, combat và AI cả bốn lớp ở phòng thử lối vào Hầm.
- [ ] Chuyển 19 cảnh theo từng chương sau khi chức năng dùng chung của chương đạt yêu cầu. Kiểm thử chiến dịch và bản Windows trước phát hành.
- Xem [tiến độ](PROGRESS_R521.md) và [kết quả kiểm thử](QA_R521.md).

- [x] Kiểm tra F3 giữ quái và tài nguyên giữa hai phòng thử, và quái đi qua sàn liền. Chạy `:core:r521Regression` cùng build Desktop/Web. Bằng chứng ngày 30/12 trong [QA](QA_R521.md).

## R5.3

- [x] Kiểm tra checksum gói RC1, ma trận binding và tích hợp combo, VFX, shader, HUD hai phòng thử.
- [x] Gỡ vệt lửa dash, bổ sung tàn ảnh từ lịch sử frame, bụi sát sàn, chế độ tắt VFX và đường cong A/B.
- [x] Kiểm kê và dọn đầu ra sinh lại được trong giai đoạn A. Xem [báo cáo dọn dẹp](CLEANUP_R53.md).
- [x] Dọn đầu ra lịch sử sau bàn giao R5.3.1, chuyển công cụ replay sang `tools/qa` và chạy lại bộ kiểm thử. Xem [kết quả đợt R5.3.1](CLEANUP_R53.md#đợt-dọn-dẹp-r531-sau-bàn-giao-qa).
- [ ] Nghiệm thu trình bày, âm thanh, hiệu năng và lượt chơi đủ bốn lớp trước phát hành.
- [ ] Nghiệm thu chiến dịch trước khi chuyển cây tài nguyên sang nhóm chức năng. Xem [checkpoint R5.3](PROGRESS_R53.md).
- [x] Chốt Dash B và nhập atlas idle R5.3.2. Xem [bằng chứng và cổng còn mở](PROGRESS_R532.md).
- [x] Dọn ZIP nguồn đã xác minh, bản Windows trùng và cache R5.3.2. Build lại Desktop/Web và chạy EXE. Xem [sổ cleanup](CLEANUP_R532.md).
- [x] Ghi đủ ba nhịp trúng trên Clockwork Guard HP chuẩn cho Rogue Native, Rogue Magic và Gadgeteer Magic. Xem [clip và trace](PROGRESS_R532.md#checkpoint-sau-cleanup-và-replay-ba-combo).
- [x] Kiểm cổng platformer Trại/Hầm theo layout bằng phím tương tác trên Desktop và Web. Ghi kết quả và phần Save/Continue còn mở trong [tiến độ hiện hành](PROGRESS.md).
- [x] Lưu và tiếp tục hai phòng platformer bằng ô thử riêng trên Desktop và Web. Giữ save chiến dịch hiện có, kiểm hồi sinh và giữ sổ thưởng.
- [x] Nối túi đồ, trang bị, giao dịch, kho, Forge và phần thưởng nhật ký vào hai phòng. Kiểm chuyển bản lưu v1–v3 sang v4 và thao tác trên Desktop/Web.
- [x] Kiểm hồi sinh Cai Ngục và chốt trước đấu trường từ Continue. Nối hợp đồng Hầm Sắt, kiểm thưởng và ngưỡng cấp 5 theo hai nhánh XP.
- [x] Replay Rogue Native qua Chơi mới, Cai Ngục đủ HP và hợp đồng Hầm Sắt ở chỉ số gốc. Cả tuyến chính và nhánh phòng bí mật đạt cấp 5.
- [x] Chuyển bốn cảnh Chương II và kiểm cổng, trạm dẫn, nhánh nhà kính và phần thưởng bằng fixture Desktop. Xem [tiến độ](PROGRESS.md).
- [x] Kiểm tuyến Chương II ở chỉ số gốc với nhánh Nhà kính, Sentinel và hợp đồng Rừng Câm, đạt ngưỡng mở mỏ.
- [x] Chuyển bốn cảnh Chương III. Kiểm bẫy, làm nguội, thưởng và ký ức bằng fixture Desktop, kiểm cổng và Continue trên Web.
- [x] Replay Chương III từ save cấp 9, hạ Giám quản đủ 700 HP, đi nhánh làm nguội và đạt cấp 13 qua hai hợp đồng Tro Đỏ.
- [x] Mở cổng cấp 13 từ save Chương III. Kiểm ba cảnh Chương IV, ghi chép, thân phận Smith và thưởng qua Desktop. Kiểm mở tuyến và Continue trên Web.
- [x] Replay Chương IV ở chỉ số gốc và cả hai biến thể hợp đồng Kho Lưu Trữ, đạt cấp 16.
- [x] Chuyển ba cảnh Chương V, kiểm cổng cấp 18, Người Gác, xác nhận và Continue của ba kết thúc.
- [x] Replay Rogue Native qua Chương V ở chỉ số gốc, hai biến thể Tuần Tra Lò Rèn Cuối, ba phase Người Gác và Tái sinh.
- [x] Nối ba nhiệm vụ cá nhân và các trang hậu truyện tương ứng, kiểm giao dịch thưởng một lần.
- [x] Chuẩn hóa Chơi mới/Tiếp tục mặc định trên Desktop và Web, kiểm chuyển lưu R5 và giữ tệp nguồn.
- [x] Vẽ thẻ tải thật khi mở chương, kiểm lượt ghé lại trên Desktop và Continue trên Web.
- [x] Hợp nhất payload runtime theo chức năng và chuyển cả hai launcher sang bootstrap platformer. Kiểm 323 asset trong JAR/Web, Chơi mới/Tiếp tục và chuyển save R5 trên hai nền tảng. Xem [checkpoint M6](PROGRESS.md#m6--hợp-nhất-runtime-platformer).
- [x] Kiểm bộ đóng gói backend, Web standalone và chế độ API riêng. JAR qua smoke HTTP với H2 in-memory.
- [x] Kiểm nạp nhạc và âm nền theo chương, crossfade và SFX trên LWJGL3. Kiểm playback Trại và Hầm sau Continue trên Chrome.
- [x] Qua đủ năm chương với bốn lớp Native, 19 cảnh, ba phase Người Gác và cả ba ending bằng replay input.
- [ ] Nhập bộ tranh loading đã duyệt, nghiệm thu phối âm, hiệu năng và bản đóng gói phát hành.
