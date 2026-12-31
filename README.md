# IRONBOUND: Echoes of the Last Forge

IRONBOUND là game hành động nhập vai chơi đơn nhìn ngang, lấy bối cảnh vương quốc công nghiệp Valdren đã sụp đổ. Sau Đêm Tàn Lửa, một người thợ rèn mất ký ức thức dậy giữa đống đổ nát. Cuộc tìm kiếm mảnh Ember Core để cứu lò rèn Trại Tro Tàn dẫn người chơi vào các hầm ngục và tàn tích máy móc.

## Trạng thái bản thử R5.3.1

Bản thử gồm Trại Tro Tàn và lối vào Hầm ngục. Hai cảnh dùng cùng vật lý platformer 120 Hz, gồm trọng lực, nhảy, lướt, thang, bục một chiều và va chạm. Bốn lớp là Smith, Runebound Warrior, Rogue Gunner và Gadgeteer. Bản thử không dùng bản lưu chiến dịch và không có AI đồng hành.

Menu thử cho phép chọn lớp trước khi vào Trại. Hai phòng dùng nền và giao diện IRONBOUND, combo cùng shader R5.3 và các pose tương ứng từ R5.2.1–R5.2.2. Hội thoại, giao dịch, nhiệm vụ, checkpoint và hành trình năm chương hiện nằm trong luồng chiến dịch R5.1. Xem [checkpoint và phạm vi QA R5.3](docs/PROGRESS_R53.md).

Chạy hồi quy vật lý, combat, phiên chơi, rèn và binding atlas bằng `gradlew.bat :core:r521Regression` từ gốc repo. Trong preview, F3 giữ trạng thái giao chiến khi đi giữa hai phòng. F7 bắt đầu lại lượt thử.

## Build từ bản clone sạch

Cần JDK đầy đủ có `jpackage`. Bản thử hiện được kiểm tra với JDK 26.0.1 và Gradle Wrapper 9.4.1. Lần đầu cần kết nối để Wrapper và Gradle tải phụ thuộc. Java dùng chung nhắm tới Java 8 để tương thích GWT.

```powershell
git clone --branch r521/architecture-refactor https://github.com/Nguyenhuy18062006/IRONBOUND-Echoes-of-the-Last-Forge.git
cd IRONBOUND-Echoes-of-the-Last-Forge
.\gradlew.bat :lwjgl3:installDist :lwjgl3:stagePlatformerPreview :html:standalone
```

Tài nguyên runtime, manifest đã xử lý và icon Windows nằm trong repo. Có thể build và mở cảnh thử từ clone sạch mà không cần giải nén thêm ZIP. Bộ bàn giao gốc R5.1.0 và R5.2.1 chỉ cần khi nhập lại art hoặc đối chiếu nguồn. Xem [quy trình asset và kiến trúc](docs/ARCHITECTURE.md). Từng trang atlas có dung lượng dưới giới hạn tệp GitHub và được theo dõi trực tiếp trong Git.

## Mở bản thử

Atlas và clip mở rộng cho phòng thử dùng cấu hình `frontend/assets/r521/presentation.json`. Xem [quy ước binding, thời lượng frame và socket](docs/ARCHITECTURE.md) và [danh sách animation/VFX cần bổ sung](docs/MISSING_ANIMATION_VFX.md).

### Desktop Windows

```powershell
.\frontend\lwjgl3\build\install\lwjgl3\bin\lwjgl3.bat --platformer-preview
```

Lệnh trên mở ngay Trại Tro Tàn. F3 chuyển tới Hầm thử. Để thử đường vào từ Main Menu và màn chọn lớp, truyền `--developer` cho cùng launcher.

Tạo app-image Windows sau khi Gradle đã tải các phụ thuộc.

```powershell
.\tools\package_r5_windows.ps1
```

EXE ở `build/windows-release/IRONBOUND-R53/IRONBOUND-R53.exe`. Giữ cả thư mục `IRONBOUND-R53` để chạy với JVM đi kèm. Dùng `-Destination` khi cần đặt app-image vào thư mục khác.

### Web

```powershell
$webRoot = (Resolve-Path frontend/html/build/standalone).Path
java -m jdk.httpserver -b 127.0.0.1 -p 8091 -d $webRoot
```

Trang standalone mặc định mở chiến dịch R5. Để chạy phòng thử R5.3 trên Web từ cùng bản build, hãy tạo trang Developer Mode.

```powershell
(Get-Content -Raw -Encoding UTF8 "$webRoot/index.html").Replace('id="game"', 'id="game" data-developer-mode="true"') |
    Set-Content -Encoding UTF8 "$webRoot/preview.html"
```

Chọn **Chơi thử R5.3.1** hoặc nhấn F3 trong [bản thử Web cục bộ](http://localhost:8091/preview.html). Shell React/Vite trong `:html:dist` và Spring Boot/JDBC ở `:backend` phục vụ thử nghiệm bảng điểm F2.

## Điều khiển phòng thử

| Phím | Hành động |
| --- | --- |
| A/D hoặc trái/phải | Di chuyển ngang |
| Space | Nhảy |
| W/S gần thang | Leo lên hoặc xuống |
| S + Space | Rơi xuyên bục một chiều |
| Shift | Lướt mặt đất hoặc trên không |
| F hoặc chuột trái | Đòn thường và combo ở Hầm |
| R hoặc chuột phải | Tích lực |
| Ctrl | Đỡ và parry |
| 1/2 | Kỹ năng lớp khi đạt ngưỡng |
| X | Nạp súng |
| Tab | Đổi phím |
| F1 | Xem điều khiển |
| F2 | Đổi ánh sáng Lite, Lit hoặc Off |
| F3 | Chuyển giữa Trại và Hầm thử |
| Alt + F2 | Bật hoặc tắt VFX để soi animation |
| Alt + F8 | Đổi đường cong vận tốc dash A/B cho lần lướt kế tiếp |

## Tài liệu cho reviewer

- [Kiến trúc và ranh giới module](docs/ARCHITECTURE.md)
- [Kiểm toán tại dccc25a](docs/audit/CURRENT_ARCHITECTURE.md), [nợ kỹ thuật](docs/audit/TECHNICAL_DEBT.md) và [kế hoạch refactor](docs/REFACTOR_PLAN_R521.md)
- [Checkpoint và QA R5.3](docs/PROGRESS_R53.md), [kiểm kê và dọn dẹp](docs/CLEANUP_R53.md)
- Lịch sử [R5](docs/PROGRESS_R5.md), [R5.2.1](docs/PROGRESS_R521.md) và [QA R5.2.1](docs/QA_R521.md)
- [Cốt truyện](docs/STORY.md), [thiết kế](docs/GDD.md) và [nguồn quy tắc canonical](docs/R5_MASTER_CHECKLIST.md)
