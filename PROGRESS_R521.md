# Tiến độ IRONBOUND R5.2.1

## Refactor từ checkpoint `dccc25a`

- Đã kiểm toán đường chạy, module, tài nguyên và nợ kỹ thuật. Mốc kiểm toán trên nhánh `r521/architecture-refactor` là `34d1a7a33cb5909295c4c55461695bf9b90e2b62`. [Báo cáo kiểm toán](docs/audit/CURRENT_ARCHITECTURE.md)
- `R5GameplayData` cấp dữ liệu canonical cho hai đường chạy hiện tại. HUD R5 nhận dữ liệu kỹ năng trực tiếp. Âm thanh đọc mức âm lượng qua `Mix`. Phòng thử gọi `PlatformSession` để xử lý vật lý, combat và thưởng EXP.
- Luồng New Game và Continue vẫn dùng chiến dịch R5. Bước tiếp theo là chia sẻ trạng thái người chơi và tích hợp lưu giữa các scene platformer trước khi thay luồng chính. Cổng bốn lớp vẫn đang mở. [Kế hoạch và tiêu chí nghiệm thu](docs/REFACTOR_PLAN_R521.md)

Nhánh `r5/platformer-overhaul` tách từ `r5/campaign` tại `2b1fb29`. Các mốc đã lưu gồm kiểm kê `58adf28`, vật lý `7ba458e`, atlas `e5fbc0d`, phòng thử `0e22688` và luồng khởi chạy cùng hai cảnh đã tinh chỉnh ở `03791b9`. Kết quả kiểm tra và các điều kiện nghiệm thu nằm trong [QA_R521.md](QA_R521.md).

| Giai đoạn | Trạng thái |
| --- | --- |
| 1. Kiểm kê | Đã giải nén overlay vào `frontend/art-source/release-r521/IRONBOUND_R5_2_1_HANDOFF`, chạy verifier hai gói và đối chiếu 12 hợp đồng. |
| 2. Vật lý, camera và điều khiển | Trại Tro Tàn và phòng Hầm mẫu dùng vật lý platformer. Có trọng lực, thang, bục một chiều, coyote, input buffer và đổi phím. |
| 3. Animation và lướt | Đã nhập 56 asset với tọa độ atlas và pivot từ manifest. Đã chạy 12 tổ hợp lớp/vũ khí. Còn nghiệm thu đầy đủ 105 frame và các chuyển tiếp. |
| 4. Combat và hiệu ứng | Phòng thử chạy chuỗi ba đòn, đòn mạnh, đỡ/parry, đạn/nạp và tám kỹ năng theo contract. Có tàn ảnh, VFX trúng đòn, hitstop, giảm rung/chớp. Còn tinh chỉnh nhịp và hiệu ứng theo từng kỹ năng. |
| 5. Địch và boss | F10 chọn đủ chín loại có thông số gốc. Đã thử đòn mở đầu, cảnh báo và tuần tra ở tầng. Còn rà alternate attack, phase, tuyến di chuyển và cân bằng. |
| 6. Nghiệm thu phòng thử | Có ảnh Main Menu, chọn lớp, Trại, Hầm phân tầng và combat thực. Đã tinh chỉnh Trại và Hầm sau khi đối chiếu ảnh. Còn rà linh hoạt từng animation, phase boss, mix và tương tác RPG. |
| 7. Bản đồ | Đã kiểm kê 19 đề xuất và đối chiếu vị trí chân, đầu thang, đích đến. Chuyển chiến dịch sau cổng nghiệm thu phòng thử. |
| 8–9. RPG, giao diện, chiến dịch, Windows | Chờ kiểm tra tích hợp và cân bằng theo chỉ số chuẩn. |

## Giai đoạn 1

- Bản sao cục bộ tại `build/r521-backup-20261225-195047` gồm save Windows, năm thư mục phân phối đã có EXE, bản sao `tools/R4Smoke.java`, `tools/import_r4.py` và diff. Hai sửa đổi R4 có sẵn vẫn ở cây làm việc.
- Gói nền dùng bản đã giải nén đủ bốn PART và DOCS_UPDATE_01. Toàn bộ 12 hợp đồng overlay khớp từng byte với R5.1.0. Overlay khớp thứ tự asset của 63 props, 34 spawn và các đích thoát trong 19 cảnh canonical.
- Đã xem trang duyệt ở Chrome offline, cùng ảnh nền và contact sheet. Ledger ghi riêng 105 frame đã repack và 0 xác nhận trong game tại thời điểm bàn giao.
- Đã xác minh hai build nền ở commit gốc. Thêm `.gitignore` cho cây nguồn giải nén và hai tài liệu theo dõi của R5.2.1.

## Các quyết định triển khai

- Tọa độ chân dùng Y tăng xuống. Vật lý và camera chạy cùng nhịp 120 Hz, renderer nội suy vị trí. Khung nhìn 960×540.
- Giai đoạn thử dùng bố cục `dungeon_entry` trong Developer Mode. Phím F3 vào phòng thử, F5 đổi lớp, F6 đổi họ vũ khí và F7 đặt lại phòng. Developer Mode dùng dữ liệu phiên riêng.
- Giữ chi phí 20 thể lực, thời gian hồi theo nguồn hiện có và cửa sổ miễn nhiễm 40–200 ms. Tốc độ lướt suy giảm theo thời gian để đạt 205 px trong 200 ms ở đường trống.

## Các tệp triển khai

- `tools/import_r521.py` kiểm tra hash texture và xuất dữ liệu runtime. Loader `R521Assets.java` dùng rect/pivot, hướng gốc, chiều cao tham chiếu và lọc nearest.
- Package `platformer` giữ sweep, chuyển động, camera và đầu vào combat ở 120 Hz. `PlatformerView.java` dựng phòng thử từ từng nền, tile, bục, thang và prop. `PlatformerBindings.java` quản lý phím riêng và bắt xung đột.
- `ClassActions.java` dùng chung thực thi kỹ năng và tài nguyên Ember giữa chiến dịch R5 và phòng thử. `CombatWarnings.java` dùng cùng các vùng đòn canonical cho hai renderer.
- Các ca chạy lại nằm trong `tools/R521MotionSmoke.java`, `tools/R521CombatSmoke.java` và `tools/R521DesktopSmoke.java`. `tools/record_r521.py` ghi replay LWJGL3 60 FPS.

## Vào phòng thử

Mở `Mo IRONBOUND R5.2.1.lnk` ở gốc GamePixel. Gói `build/windows-release/IRONBOUND-R521` chứa `IRONBOUND-R521.exe` và JVM. EXE mở thẳng Trại platformer. F3 đổi giữa Trại và Hầm thử. F1 hiện hướng dẫn. Tab mở đổi phím. F4 hiện va chạm, F5 đổi lớp, F6 đổi vũ khí, F7 đặt lại, F8/F9 giảm hiệu ứng và F10 đổi địch trong Hầm. Phím L chọn ngưỡng thử cấp 1, 3 và 7. Lựa chọn thử giữ HP và sát thương gốc của địch.

Khi cần kiểm tra đường từ menu, chạy `frontend/lwjgl3/build/install/lwjgl3/bin/lwjgl3.bat --developer` và chọn **Chơi thử R5.2.1**. Màn chọn lớp dẫn đến Trại thử của lớp vừa chọn. Bản preview dùng dữ liệu phiên riêng. Chuyển cảnh F3 phục vụ kiểm thử.

## Lượt rà tích hợp và hình ảnh

- EXE trước đây mặc định `--developer`. Chọn New Game khởi tạo `ExplorationView(pixel, null, null, null)`, vì vậy renderer đọc atlas, map và HUD R4 từ `exploration/`. Đường đó đã được thay bằng menu R5, chọn lớp và Trại platformer. App-image mới chỉ đóng gói các ảnh R5.1 được dùng lại và atlas R5.2.1. JAR giữ cấu hình combat và phông tiếng Việt dùng chung.
- Trại lấy nền R5.1 theo `baseBackground` của layout R5.2.1, đặt căn theo mặt sàn rồi cuộn phông ở tỉ lệ phủ viewport. Nhân vật thử cao 116 px, NPC 108 px ở 960×540. Kích thước sprite dùng một hệ số trên cả hai trục. Art bổ sung của Trại và Hầm gồm mố đỡ, xích, các đầu nối nền, bóng chân, tàn lửa và lớp không khí.
- Đã chuyển vật lý và trình bày của hai cảnh mẫu. Trại còn chờ nối hội thoại, thương nhân, kho, bảng nhiệm vụ, bãi tập và cổng nhiệm vụ chính thức. Các cảnh sau lối vào Hầm, save/Continue platformer của chiến dịch và nghiệm thu đủ năm chương vẫn đang chờ.
- [Kiểm toán kiến trúc](docs/ARCHITECTURE.md) ghi vai trò các module, vòng phụ thuộc package và ranh giới refactor. [QA](QA_R521.md) ghi asset thực tế, kiểm tra EXE và các tệp đã dọn.

## 30/12 · Trại và Hầm trong cùng phiên thử

Bốn lớp đã qua ca chuyển phòng trong mô phỏng. Input LWJGL3 của Smith đi từ Trại sang Hầm, đánh gây sát thương, quay về Trại rồi trở lại đúng con địch bị thương. Sổ EXP dùng ID spawn tương thích chiến dịch. Địch có thể qua các đoạn sàn liền cùng độ cao. Lưu phiên platformer, replay bounty và cổng bốn lớp còn mở.

## Binding mở rộng và sự kiện hiệu ứng

Checkpoint session local là `6bba100`. Phòng thử đã đọc binding native từ JSON, hỗ trợ thời lượng khác nhau theo frame và socket theo pivot của frame. Hiệu ứng chạm, đỡ, parry, nhả đạn và bụi có thể gồm nhiều clip, chia lớp sau/trước nhân vật. Ca input 12 tổ hợp đi qua giao chiến rồi quay lại đúng địch bị thương. Bốn video native và ảnh hai lần chuyển phòng nằm ở `build/r521-checkpoint/presentation-*-*`. Cần tiếp tục đối chiếu contact, socket thật và đòn theo phase.
