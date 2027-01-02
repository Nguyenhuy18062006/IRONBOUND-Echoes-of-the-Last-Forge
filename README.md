# IRONBOUND: Echoes of the Last Forge

IRONBOUND là game hành động nhập vai chơi đơn nhìn ngang, lấy bối cảnh vương quốc công nghiệp Valdren đã sụp đổ. Sau Đêm Tàn Lửa, một người thợ rèn mất ký ức thức dậy giữa đống đổ nát. Cuộc tìm kiếm mảnh Ember Core để cứu lò rèn Trại Tro Tàn dẫn người chơi vào các hầm ngục và tàn tích máy móc.

## Trạng thái chiến dịch

Chiến dịch platformer gồm Trại Tro Tàn và năm chương, tổng cộng 19 cảnh. Các cảnh dùng vật lý 120 Hz, gồm trọng lực, nhảy, lướt, thang, bục một chiều và va chạm. Bốn lớp là Smith, Runebound Warrior, Rogue Gunner và Gadgeteer.

Tuyến chính và các nhánh có hợp đồng săn quái, trang bị, lò rèn, nhiệm vụ cá nhân và ba kết thúc. Đã đi hết năm chương bằng replay Rogue Native. Xem các lớp và hạng mục đang chờ nghiệm thu trong [sổ tiến độ](docs/PROGRESS.md).

## Build từ bản clone sạch

Cần JDK đầy đủ có `jpackage`. Bản thử hiện được kiểm tra với JDK 26.0.1 và Gradle Wrapper 9.4.1. Lần đầu cần kết nối để Wrapper và Gradle tải phụ thuộc. Java dùng chung nhắm tới Java 8 để tương thích GWT.

```powershell
git clone --branch r521/architecture-refactor https://github.com/Nguyenhuy18062006/IRONBOUND-Echoes-of-the-Last-Forge.git
cd IRONBOUND-Echoes-of-the-Last-Forge
.\gradlew.bat :lwjgl3:installDist :html:standalone
```

Tài nguyên runtime, manifest đã xử lý và icon Windows nằm trong repo. Có thể build và mở cảnh thử từ clone sạch mà không cần giải nén thêm ZIP. Bộ bàn giao gốc R5.1.0 và R5.2.1 chỉ cần khi nhập lại art hoặc đối chiếu nguồn. Xem [quy trình asset và kiến trúc](docs/ARCHITECTURE.md). Từng trang atlas có dung lượng dưới giới hạn tệp GitHub và được theo dõi trực tiếp trong Git.

## Chạy chiến dịch

Atlas và clip mở rộng cho phòng thử dùng cấu hình `frontend/assets/r521/presentation.json`. Xem [quy ước binding, thời lượng frame và socket](docs/ARCHITECTURE.md) và [danh sách animation/VFX cần bổ sung](docs/MISSING_ANIMATION_VFX.md).

### Desktop Windows

```powershell
.\frontend\lwjgl3\build\install\lwjgl3\bin\lwjgl3.bat
```

**Chơi mới** chạy phim mở đầu, chọn lớp, thức tỉnh rồi vào Trại Tro Tàn. Dùng **Về menu** trong màn tạm dừng để lưu. **Tiếp tục** ưu tiên bản lưu platformer hiện có. Nếu chỉ có bản R5 tương thích, game tạo bản chuyển đổi riêng khi chọn Tiếp tục và giữ tệp nguồn. Trên Windows, hai tệp nằm trong thư mục `.ironbound` của người chơi.

Tạo app-image Windows sau khi Gradle đã tải các phụ thuộc. Script dùng Python để kiểm tra bản mới có chạy LWJGL3 trước khi thay bản hiện hành.

```powershell
.\tools\package_r5_windows.ps1
```

EXE ở `build/windows-release/IRONBOUND-R53/IRONBOUND-R53.exe`. Giữ cả thư mục `IRONBOUND-R53` để chạy với JVM đi kèm. Dùng `-Destination` khi cần đặt app-image vào thư mục khác.

### Web

```powershell
$webRoot = (Resolve-Path frontend/html/build/standalone).Path
java -m jdk.httpserver -b 127.0.0.1 -p 8091 -d $webRoot
```

Trang `index.html` mở chiến dịch platformer và lưu trong trình duyệt. Cách chạy replay trên Chrome có trong [hướng dẫn QA](tools/qa/README.md).

## Điều khiển

| Phím | Hành động |
| --- | --- |
| A/D, Space, Shift | Đi ngang, nhảy, lướt |
| W/S, S + Space | Leo gần thang, rơi xuyên bục một chiều |
| Chuột trái | Nhấn đánh, giữ từ 160 ms để tích lực rồi nhả |
| Chuột phải | Đỡ và parry |
| R, Q/E | Nạp đạn, dùng kỹ năng đã mở |
| Tab, J, M | Túi đồ, nhật ký, bản đồ |
| 1, 2, 3 | Bình hồi phục, bình Ember, Rune đã khảm |
| F, Esc | Tương tác, tạm dừng hoặc quay lại |

Cài đặt cho phép đổi phím. Tại Trại, dùng F ở lò rèn, quầy thương nhân hoặc tủ kho để mở giao diện tương ứng.

## Tài liệu cho reviewer

- [Kiến trúc và ranh giới module](docs/ARCHITECTURE.md)
- [Kiểm toán tại dccc25a](docs/audit/CURRENT_ARCHITECTURE.md), [nợ kỹ thuật](docs/audit/TECHNICAL_DEBT.md) và [kế hoạch refactor](docs/REFACTOR_PLAN_R521.md)
- [Tiến độ thực tế](docs/PROGRESS.md), [kiểm kê và dọn dẹp](docs/CLEANUP_R532.md)
- Lịch sử [R5](docs/PROGRESS_R5.md), [R5.2.1](docs/PROGRESS_R521.md) và [QA R5.2.1](docs/QA_R521.md)
- [Cốt truyện](docs/STORY.md), [thiết kế](docs/GDD.md) và [nguồn quy tắc canonical](docs/R5_MASTER_CHECKLIST.md)
