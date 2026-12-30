# IRONBOUND: Echoes of the Last Forge

IRONBOUND là game hành động nhập vai chơi đơn nhìn ngang, lấy bối cảnh vương quốc công nghiệp Valdren đã sụp đổ. Sau Đêm Tàn Lửa, một người thợ rèn mất ký ức thức dậy giữa đống đổ nát. Cuộc tìm kiếm mảnh Ember Core để cứu lò rèn Trại Tro Tàn dẫn người chơi vào các hầm ngục và tàn tích máy móc.

## Trạng thái nhánh R5.2.1

Bản thử gồm Trại Tro Tàn và lối vào Hầm ngục. Hai cảnh dùng cùng vật lý platformer 120 Hz, gồm trọng lực, nhảy, lướt, thang, bục một chiều và va chạm. Bốn lớp là Smith, Runebound Warrior, Rogue Gunner và Gadgeteer. Bản thử không dùng bản lưu chiến dịch và không có AI đồng hành.

Menu thử cho phép chọn lớp trước khi vào Trại. Nút Chơi thử và EXE R5.2.1 đã tách khỏi renderer R4. Cảnh Trại hiện là bản thử môi trường. Hội thoại và giao dịch NPC, mở khóa cổng, nhiệm vụ, checkpoint và hành trình năm chương vẫn ở luồng chiến dịch R5.1. Ba kết thúc và cốt truyện dùng dữ liệu canonical đã có. Các bước chuyển chiến dịch được ghi trong [tiến độ R5.2.1](PROGRESS_R521.md).

Chạy bốn bộ hồi quy vật lý, combat, phiên chơi và rèn bằng `gradlew.bat :core:r521Regression` từ gốc repo. Trong preview, F3 giữ trạng thái giao chiến khi đi giữa hai phòng. F7 bắt đầu lại lượt thử.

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

EXE ở `build/windows-release/IRONBOUND-R521/IRONBOUND-R521.exe`. Giữ cả thư mục `IRONBOUND-R521` để chạy với JVM đi kèm. Dùng `-Destination` nếu muốn giữ riêng một bản kiểm thử khác. Gói này nạp dữ liệu phòng thử, atlas R5.2.1 và tài nguyên R5.1.0 được tái sử dụng.

### Web

```powershell
$webRoot = (Resolve-Path frontend/html/build/standalone).Path
java -m jdk.httpserver -b 127.0.0.1 -p 8091 -d $webRoot
```

Trang standalone mặc định mở chiến dịch R5 còn dùng bố cục cũ. Để thử cảnh R5.2.1 trên Web từ cùng bản build, trước khi phục vụ hãy tạo trang Developer Mode riêng.

```powershell
(Get-Content -Raw -Encoding UTF8 "$webRoot/index.html").Replace('id="game"', 'id="game" data-developer-mode="true"') |
    Set-Content -Encoding UTF8 "$webRoot/preview.html"
```

Mở [bản thử Web cục bộ](http://localhost:8091/preview.html), rồi chọn **Chơi thử R5.2.1** hoặc nhấn F3. Shell React/Vite trong `:html:dist` và Spring Boot/JDBC ở `:backend` phục vụ thử nghiệm bảng điểm F2. Desktop và Web standalone không cần server điểm hoặc database để chơi.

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
| F3 | Chuyển giữa Trại và Hầm thử |

## Tài liệu cho reviewer

- [Kiến trúc và ranh giới module](docs/ARCHITECTURE.md)
- [Kiểm toán tại dccc25a](docs/audit/CURRENT_ARCHITECTURE.md), [nợ kỹ thuật](docs/audit/TECHNICAL_DEBT.md) và [kế hoạch refactor](docs/REFACTOR_PLAN_R521.md)
- [Tiến độ và giới hạn hiện tại](PROGRESS_R521.md)
- [QA, ảnh đã chụp và cách chạy lại](QA_R521.md)
- [Cốt truyện](docs/STORY.md), [thiết kế](docs/GDD.md) và [nguồn quy tắc canonical](docs/R5_MASTER_CHECKLIST.md)
