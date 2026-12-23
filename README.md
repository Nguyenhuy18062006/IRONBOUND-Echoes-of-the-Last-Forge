# IRONBOUND: Echoes of the Last Forge

IRONBOUND is a single-player, side-view 2D action RPG set in Valdren, a ruined industrial kingdom. Its pixel art draws on dark fantasy, steampunk machinery, and Gothic architecture.

After the Night of Fallen Embers, a smith with no memory wakes among the wreckage. Ashen Camp needs a fragment of the Ember Core to keep its forge alive. The search leads through a forgotten dungeon and into the remains of the machines that once kept Valdren running.

## Bản Desktop R5

Chọn một trong bốn lớp, nhận nhiệm vụ đầu tiên từ thợ rèn trưởng ở Trại Tro Tàn rồi đi qua năm chương. Cài đặt âm lượng, phụ đề và hiển thị được lưu cục bộ. Tiếp tục dùng checkpoint trong bản lưu tại `%USERPROFILE%\.ironbound\campaign-r5.json`.

Các hạng mục đã kiểm thử và giới hạn của bản đang phát triển nằm trong [tiến độ R5](PROGRESS_R5.md). Dữ liệu truyện, gameplay và tài nguyên chính thức được liệt kê trong [checklist R5](docs/R5_MASTER_CHECKLIST.md).

## Technology and architecture

| Path | Responsibility |
| --- | --- |
| `frontend/core` | Shared Java/libGDX client with fixed-step gameplay, scene simulation and rendering |
| `frontend/html` | GWT/WebGL launcher and standalone static web build |
| `frontend/lwjgl3` | LWJGL3 desktop launcher and distribution |
| `frontend/assets` | Processed runtime assets included in both clients |
| `frontend/art-source` | Tài nguyên gốc và dữ liệu bàn giao R5, cùng bản lưu các đời trước |
| `backend`, `database` | Spring Boot and H2/MySQL experiments. Standalone gameplay runs independently |
| `tools` | Asset audit/import and desktop smoke test |

## Prerequisites

- JDK 26.0.1 for the tested build environment. The shared client targets Java 8 bytecode for Web compatibility.
- A WebGL-capable browser for the web client.
- The repository includes Gradle Wrapper 9.4.1. The first build downloads Gradle and project dependencies.
- Node.js is needed only for the optional React shell build (`:html:dist`).

## Run on Windows

Clone the repository and run commands from its root. On macOS or Linux, use `./gradlew` in place of `.\gradlew.bat`.

### Desktop

```powershell
.\gradlew.bat :lwjgl3:run
```

To build a desktop distribution, run `.\gradlew.bat :lwjgl3:installDist` and launch `frontend\lwjgl3\build\install\lwjgl3\bin\lwjgl3.bat`.

### Gói EXE Windows

Sau khi bố trí bộ bàn giao R5 theo [hướng dẫn tích hợp](docs/R5_MASTER_CHECKLIST.md), chạy bằng PowerShell từ gốc repo. Lệnh dùng `jpackage.exe` trong JDK và cần Gradle đã có cache phụ thuộc.

```powershell
$env:GRADLE_USER_HOME = (Resolve-Path .gradle/tool-home).Path
.\tools\package_r5_windows.ps1 -Destination 'build/r5-windows-local'
```

Mở `build\r5-windows-local\IRONBOUND\IRONBOUND.exe`. Chọn đích mới nếu đã có bản đóng gói ở đó. Người chơi chỉ cần giữ cả thư mục `IRONBOUND` để chạy với Java Runtime đi kèm.

### Developer Mode

Windows Desktop can opt in from the same launcher with `.\gradlew.bat :lwjgl3:run --args="--developer"` or by passing `--developer` to the installed script. Press **F2** from that menu to open the three-wave combat test room.

### Web

```powershell
.\gradlew.bat :html:standalone
$webRoot = (Resolve-Path frontend/html/build/standalone).Path
java -m jdk.httpserver -b 127.0.0.1 -p 8091 -d $webRoot
```

Open [localhost:8091](http://localhost:8091).

## Controls

| Input | Action |
| --- | --- |
| Enter / chuột trái | Chọn và xác nhận trong menu |
| WASD / phím hướng | Di chuyển theo chiều ngang và chiều sâu |
| E | Tương tác, nói chuyện, thu vật chứng hoặc qua cổng |
| Space | Lướt theo hướng mặt nếu đứng yên. Giữ hướng + Space để chọn hướng lướt |
| F / chuột trái | Đòn thường. Nhấn F để phản đòn sau parry |
| Giữ và nhả R / chuột phải | Đòn phụ theo vũ khí đang dùng |
| Shift | Đỡ. Bắt đầu đỡ đúng nhịp để parry |
| X | Nạp đạn khi dùng súng |
| 1 / 2 / 3 | Kỹ năng lớp ở Lv.3/Lv.7 và Rune đã khảm |
| I / J / M | Túi đồ, nhật ký và bản đồ |
| Tab | Bỏ qua hướng dẫn trong gameplay hoặc chuyển mục trong giao diện quản lý |
| F1 | Tập lại ở Trại Tro Tàn |
| Esc | Tạm dừng hoặc quay lại trong giao diện |
| F2 | Phòng thử nghiệm ba đợt trong Developer Mode |

## Development status

The [roadmap](docs/ROADMAP.md) describes the remaining single-player stages. See [progress](docs/PROGRESS.md), [testing](docs/TESTING.md), [architecture](docs/ARCHITECTURE.md), [asset audit](docs/ASSET_AUDIT.md), and [contributor instructions](AGENTS.md).
