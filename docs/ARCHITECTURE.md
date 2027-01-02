# Kiến trúc IRONBOUND R5.2.1

## Module và đường chạy

| Phần | Trách nhiệm và sử dụng thực tế |
| --- | --- |
| `frontend/core` · Gradle `:core` | Menu, gameplay, điều phối màn, dữ liệu RPG và renderer libGDX dùng chung. Java 8 theo cấu hình compiler để GWT và JVM cùng dùng được. |
| `frontend/lwjgl3` · Gradle `:lwjgl3` | Launcher LWJGL3, cửa sổ, icon Windows, đóng gói và save trên hệ thống tệp. `:installDist` tạo cùng một JAR đã lọc tài nguyên cho kiểm thử và app-image Windows. |
| `frontend/html` · Gradle `:html` | GWT biên dịch mã chung từ `:core`. `:html:standalone` chạy WebGL từ HTML tĩnh. `:html:dist` ghép WebGL với shell React/Vite thử nghiệm. |
| `frontend/main.jsx` và `frontend/package.json` | Shell thực nghiệm. Nhận sự kiện kết thúc các lượt F2 và gọi `/api/runs`. React, React DOM và Vite phục vụ luồng `:html:dist`. |
| `backend` · Gradle `:backend` | Spring Boot Java 17, REST lưu và đọc kết quả lượt chơi thử. JDBC ghi `game_run` vào H2 mặc định hoặc MySQL với profile tương ứng. `-PapiOnly` có thể build API riêng. |
| `database/schema.sql` | Lược đồ bảng `game_run` của phía server, có ràng buộc vàng, đợt và thời gian. Save chiến dịch do client quản lý. |

```mermaid
flowchart LR
    D["Desktop LWJGL3"] --> C["Core Java / libGDX"]
    W["Web GWT standalone"] --> C
    C --> A["Asset runtime R5.1 và R5.2.1"]
    D --> F["DesktopSaveStore"]
    W --> P["PreferenceSaveStore"]
    R["Shell React/Vite thử nghiệm"] --> W
    R --> S["Spring Boot /api/runs"]
    S --> B["H2 hoặc MySQL"]
```

Desktop và Web biên dịch cùng `GearsmithGame`, `PlatformMotion`, `DungeonEncounter` và các renderer. Hai launcher nhận khác biệt về thiết bị, viewport và lưu trữ. `settings.gradle` chỉ nối hai module client với `:core`. Việc server ghép `:html:dist` là phụ thuộc ở bước đóng gói. Đường chạy standalone không cần API hay cơ sở dữ liệu. Luồng F2 lịch sử chỉ được bật từ shell báo kết quả có khai báo `data-report-runs`.

## Package

| Package | Trách nhiệm |
| --- | --- |
| `gearsmith.game` | `GearsmithGame` điều phối màn hình, vòng render và giao dịch lưu. `CellarRun` và `DeveloperRoom` thuộc phòng thử F2 lịch sử. |
| `gearsmith.game.application` | `PlatformSession` điều phối input đã chuẩn hóa, vật lý, combat và thưởng EXP ở hai cảnh thử. Package này dùng Java và kiểu gameplay. |
| `gearsmith.game.config` | `R5GameplayData` chuyển JSON canonical thành encounter, profile địch, vũ khí dùng chung và bảng thưởng cho hai luồng hiện hành. |
| `gearsmith.game.platformer` | `PlatformWorld` lưu solid, one-way, thang và truy vấn hình học. `PlatformMotion` mô phỏng chạy, nhảy, rơi, thang và lướt ở 120 Hz. `PlatformCamera` theo nhân vật và nội suy. `PlatformCombat` nối bộ đệm input, đòn nối và truy vấn địa hình với combat dùng chung. |
| `gearsmith.game.combat` | `DungeonEncounter` giữ HP, thời điểm gây sát thương, đạn, guard/parry, AI, phase và kết quả trúng. `EnemyAttack` mô tả vùng đòn. `DodgeAction` giữ stamina và i-frame. `ClassActions`, `ClassSkill` và `RuneCast` giữ dữ liệu và thời điểm thi triển. |
| `gearsmith.game.scene` | `PlatformerView` nối hai cảnh mẫu, input, atlas, camera, âm thanh và HUD. `Exploration` giữ luồng chiến dịch R5, cổng và tương tác. `ExplorationView` xử lý dữ liệu, inventory, bounty, nhiệm vụ, save và trình bày chiến dịch hiện hành. `R5SceneArt`, `CombatWarnings`, `OpeningTutorial` và `BountyRun` đảm nhiệm trình bày hoặc luồng riêng. |
| `gearsmith.game.assets` | `R5Assets` đọc nhóm ảnh UI, nền, props và art R5.1 dùng lại. `R521Assets` đọc asset ID, clip, atlas page, rect, pivot và tỉ lệ cố định từ atlas bàn giao. |
| `gearsmith.game.progression` | `LevelProgression` sở hữu EXP và thưởng một lần. `GearLedger` quản lý trạng thái trang bị, kho, độ bền và dữ liệu forge. `ForgeService` thực thi giá, xác suất, bảo hộ và pity. |
| `gearsmith.game.save` | DTO và kiểm tra JSON `CampaignSave`, cổng `SaveStore`, triển khai Preferences cho Web. Desktop dùng `DesktopSaveStore` ghi qua tệp tạm và thay thế nguyên tử. Phòng thử R5.2.1 không khởi tạo cổng save chiến dịch. |
| `gearsmith.game.ui`, `gearsmith.game.presentation.hud`, `gearsmith.game.audio` | Menu, chọn lớp, cinematic, journal, bản đồ, túi đồ và lò rèn. HUD R5 nhận dữ liệu hiển thị. Audio nhận ID sự kiện và hàm tra âm lượng để quản lý loop và crossfade. |
| `gearsmith.desktop`, `gearsmith.web`, `gearsmith.server` | Tích hợp nền tảng ở ngoài gameplay. Server chỉ nhận và truy vấn bảng điểm thử nghiệm. |

## Vòng game ở hai cảnh platformer

```mermaid
flowchart TD
    A["Đọc input và thời gian render"] --> B["Tích lũy thời gian và giữ input một lần"]
    B --> C["Tick 1/120 giây"]
    C --> D["PlatformSession.move · vật lý và va chạm"]
    D --> G["Camera theo tọa độ chân"]
    G --> E["PlatformSession.resolveCombat · AI, đạn và EXP"]
    E --> F["Trình bày kết quả trúng, pose, VFX và âm thanh"]
    F --> H{"Còn tick trong tích lũy?"}
    H -->|Có| C
    H -->|Hết| I["Nội suy và vẽ màn 960 × 540"]
```

`PlatformerView` đệm phím nhảy, lướt và đánh tới tick tiếp theo. `PlatformMotion` tính tọa độ chân, gia tốc, coyote và va chạm. AI trong phòng Hầm dùng truy vấn mặt đứng và đường ngắm của `PlatformWorld`. Hitstop chỉ bắt đầu từ kết quả trúng ở combat. Renderer đọc frame theo thời gian, chuyển tọa độ Y tăng xuống sang Y tăng lên một lần, áp dụng pivot và nội suy giữa tick. Rơi xuyên bục và thang dùng dữ liệu hình học riêng. Tại Trại, đòn đánh bị khóa theo phạm vi phòng thử an toàn.

Platformer nạp hình học của 19 cảnh từ `r521/layouts.json`. `PlatformSceneData` đối chiếu ID và chỉ số prop, địch, cổng, phần thưởng sau giao chiến với manifest chiến dịch R5. Cổng lấy điều kiện từ manifest. `PlatformCampaign` giữ cờ, mục tiêu, lần nhận thưởng và cấp yêu cầu.

## New Game và Continue hiện tại

```mermaid
flowchart TD
    M["Main Menu"] -->|New Game| I["Xác nhận nếu có save · intro · chọn lớp"]
    I --> A["Awakening"]
    A --> N["Khởi tạo Trại platformer · lưu cờ mở đầu"]
    M -->|Continue| V["SaveStore · kiểm tra PlatformSave v1–v5"]
    V -->|Chỉ có R5 tương thích| L["LegacyCampaignMigration · ghi sang ô platformer"]
    V --> R["Phục hồi lớp, checkpoint và tiến trình"]
    L --> R
    N --> C["Chiến dịch dùng PlatformSession và PlatformerView"]
    R --> C
    R -->|Đã chọn kết thúc trong đấu trường| E["Hậu truyện"]
```

Launcher LWJGL3 và trang GWT mặc định dùng cùng bootstrap platformer. Bộ chuyển lưu R5 ghép điểm sinh địch theo ID canonical, đưa cờ, đạo cụ và thưởng đã nhận sang sổ platformer. Ô nguồn R5 dùng riêng khi chuyển đổi. Đường `ExplorationView` và shell báo lượt F2 còn được giữ cho QA lịch sử.

## Kết quả rà soát

- Gradle có đồ thị phụ thuộc một chiều giữa các module. Ở mốc kiểm toán, `scene`, `ui` và `audio` tạo thành một vòng import Java. Hiện HUD nhận trạng thái kỹ năng qua tham số và audio nhận `Mix` từ bootstrap. `scene` không còn import `ui`, `audio` không còn import `ui`. Túi đồ, lò rèn và journal vẫn gọi `ExplorationView`.
- `ExplorationView` khoảng 1.608 dòng, `DungeonEncounter` 914, `GearsmithGame` khoảng 900 và `PlatformerView` gần 800 khi rà soát. Điểm gây khó kiểm thử là phương thức render đồng thời xử lý nhiều giao dịch, input, đồng hồ, UI và audio. Số dòng giúp xác định nơi đọc kỹ.
- `Exploration` và `PlatformCombat` hiện sở hữu hai đường ghép vật lý với cùng combat. `ExplorationView` và `PlatformerView` cũng dùng hai vòng tích lũy và xử lý hiệu ứng khác nhau. Hình học bộ đệm, `DungeonEncounter`, `ClassActions`, `GearLedger`, `ForgeService` và `LevelProgression` là các phần có thể tái sử dụng.
- AI và projectile hiện nằm cùng `DungeonEncounter`. Hệ thống hoạt ảnh chưa sở hữu luật damage, nhưng timing gốc combat vẫn được đọc một phần từ cấu hình clip. Loại bỏ liên kết bằng dữ liệu timing canonical chỉ sau khi có ca đối chiếu startup, active và recovery.
- Hai loader atlas có phần cache texture và sample frame tương tự. Schema R5 và overlay khác nhau. Chỉ gom lớp texture/cache dùng chung nếu kiểm thử rect, pivot, scale, alpha và GWT chứng minh giữ nguyên.
- `Combat`, `progression` và `save` vẫn có bộ đọc JSON libGDX ở một số lớp dữ liệu. Physics thuần Java. Logic AI, quest, inventory và persistence có thể được cô lập thêm qua dữ liệu kiểu mạnh và cổng giao dịch khi chuyển cảnh chiến dịch.

## Ranh giới đích sau khi nghiệm thu slice

1. Giữ bốn Gradle module hiện có. Trong `:core`, dùng một bộ mô phỏng 120 Hz nhận input đã chuẩn hóa. Renderer, audio và UI đọc snapshot cùng sự kiện combat. Không di chuyển hàng loạt package vì mục đích hình thức.
2. Khi chuyển Trại sang mô phỏng platformer của chiến dịch, trích trạng thái phòng và dùng chung cổng `SaveStore`, giao dịch nhiệm vụ và tương tác. UI nhận trạng thái hiển thị và gọi lệnh gameplay rõ tên.
3. Đưa từng scene qua kiểm tra va chạm, highlight vùng đòn, gắn ID canonical, lưu checkpoint và xác nhận Web/Desktop. Sau khi campaign không còn caller thì cô lập renderer độ sâu và công cụ R4 thành luồng lưu trữ lịch sử.
4. Chỉ cân nhắc tách `:simulation` thuần Java khỏi `:core` khi parser, snapshot và các phụ thuộc libGDX đã tách ổn định. `:backend` và SQL giữ vai trò riêng theo lộ trình online.

## Phân loại tệp và kiểm thử

| Vị trí | Phân loại |
| --- | --- |
| `frontend/*/src/main`, `backend/src/main`, `database/schema.sql` | Mã nguồn, cấu hình và dữ liệu có phiên bản. |
| `frontend/assets/r5`, `frontend/assets/r521` | Asset runtime đã nhập. Một số font, âm thanh và JSON canonical dùng chung với `exploration/`. App-image preview loại các ảnh legacy khỏi JAR. |
| `frontend/art-source`, ZIP bàn giao | Nguồn, giấy tờ bàn giao và bản rollback. Các bộ nhập `tools/import_r*.py` là ranh giới từ nguồn sang runtime. |
| `docs` | Thiết kế, tiến độ, kết quả kiểm tra và tiêu chí nghiệm thu. |
| `tools/*Smoke.java`, `tools/record_r521.py` | Kiểm tra mô phỏng và playback input. Các ca này chạy bằng lệnh riêng với tài nguyên Desktop, ngoài Gradle `test`. |
| `build`, `frontend/*/build`, `.gradle` | EXE, JAR, Web build, ảnh, replay, bản sao lưu làm việc và cache cục bộ. Chỉ bản mới trong `build/windows-release` dùng để mở game. |

Xem [báo cáo kiểm tra](QA_R521.md) để chạy lại ca vật lý, kỹ năng, đóng gói, WebGL và Desktop. Xem [lộ trình](ROADMAP.md) để đối chiếu thứ tự chuyển cảnh và mốc giữ tương thích save.

## Trình bày R5.3 và kiến trúc đích

`PlatformMotion` tích phân đường cong lướt theo bước cố định. `PlatformerView` đưa vị trí chân, hướng và frame atlas cùng tick vào `DashEffects`. Hiệu ứng dash và shader nằm trong `presentation`. `R521Assets` giải binding từng hành động từ R5.3, sau đó R5.2.2 và R5.2.1 hoặc art R5 dùng chung. `DungeonEncounter` cấp thời điểm chạm và ID đòn để nội suy clip quanh marker, cùng các sự kiện sát thương và nhả đạn.

```mermaid
flowchart LR
    Launcher["Desktop / Web"] --> View["PlatformerView"]
    View --> Session["PlatformSession · 120 Hz"]
    Session --> Motion["PlatformMotion"]
    Session --> Combat["DungeonEncounter"]
    View --> Art["R521Assets · binding và atlas"]
    View --> FX["DashEffects · CombatEffects · ForgeLighting"]
    FX --> Art
```

Sau khi nghiệm thu gameplay và chiến dịch, hợp nhất đường runtime và phân loại payload theo chức năng.

```text
GamePixel/
├── frontend/
│   ├── core/
│   ├── lwjgl3/
│   ├── html/
│   └── assets/
│       ├── characters/
│       ├── enemies/
│       ├── environments/
│       ├── weapons/
│       ├── effects/
│       ├── shaders/
│       ├── materials/
│       ├── audio/
│       ├── ui/
│       └── data/
├── backend/
├── database/
├── docs/
├── tools/
├── gradle/
├── build/
├── .gitignore
├── AGENTS.md
├── build.gradle
├── settings.gradle
├── gradlew
├── gradlew.bat
└── README.md
```

Tạo từng thư mục khi có payload thực tế. Đối chiếu ID và hash trước khi chuyển từng nhóm, đồng thời cập nhật Java, JSON, manifest, tra cứu động, fallback, Gradle và công cụ nhập/kiểm tra. Chạy hồi quy và hai launcher ở mỗi bước. Giữ art gốc theo quy ước của dự án. Sau khi bỏ hoàn toàn đường cũ, build và chạy từ clone sạch, xác minh app-image chính thức, rồi dùng Git tag và release để theo dõi phiên bản tiếp theo.

## Chuyển phòng trong phiên thử

### Binding animation và VFX

`frontend/assets/r521/presentation.json` ánh xạ `heroBindings[lớp/họ][action]` tới `asset` và `clip`. Với cung và trượng, runtime tiếp tục tra binding bàn giao trong `art.json` khi chưa có override. Có thể thêm pose thi triển theo chính ID kỹ năng. Mỗi clip chấp nhận `frameDurationsMs` theo thứ tự `frameIndices`. Khi gameplay cung cấp thời lượng đòn, renderer co giãn toàn bộ timeline theo cùng tỉ lệ. Damage và release chạy ở tick mô phỏng.

Trong đầu vào importer, `frames[i].socketsPx` ánh xạ tên socket tới cặp [x,y] từ góc trái trên của frame đã đóng gói. Runtime lưu thành `assets[id].frameSockets[index][socket]`. Renderer trừ pivot, áp dụng scale rồi lật X theo hướng gốc. Khi chưa có socket, hiệu ứng dùng `offset` theo pixel logic, X hướng về phía trước và Y hướng lên.

`CombatEffects` nhận ID sự kiện và biến thể (họ vũ khí, lớp, ID đòn hoặc ID kỹ năng). `events[event][variant]` hoặc khóa mặc định `*` chọn một mảng thành phần, mỗi phần có asset, clip, thời lượng ms, chiều cao, offset, socket tùy chọn và lớp vẽ back/front. Hiệu ứng nhận tọa độ tại tick xảy ra sự kiện, giữ nguyên điểm chạm khi nhân vật rời đi và đọc tùy chọn giảm flash khi vẽ. Danh sách art cần bổ sung ở [MISSING_ANIMATION_VFX.md](MISSING_ANIMATION_VFX.md).

### Trạng thái khi đi qua cửa

Cổng Trại/Hầm lấy vùng tương tác và điểm đến từ layout. Lối tương tác trao phiên đang chạy cho phòng đích. `PlatformSession.enterRoom` giữ encounter của người chơi, né, tiến trình và mảng địch theo phòng. Motion, liên kết input và camera dùng hình học của đích. Vật phóng thuộc phòng vừa rời. Vị trí và HP của địch được phục hồi khi quay lại. ID thưởng lấy từ spawn gốc qua `canonicalIndex`, dùng cùng quy tắc với save R5. F3, F5–F7 thuộc bộ điều khiển QA. Giao dịch kho, cờ nhiệm vụ và SaveStore của platformer theo dõi trong [tiến độ](PROGRESS.md).

`GearsmithGame` giữ atlas, shader, audio và cấu hình đã đọc của phòng thử theo vòng đời ứng dụng. Các view trong phiên chia sẻ tài nguyên này. Túi đồ, lò rèn và nhật ký nhận các hợp đồng của `CampaignPanels`. Luồng chiến dịch hiện cung cấp các hợp đồng đó qua `ExplorationView`.

Platformer dùng `PlatformSave` với ID scene/spawn, trạng thái người chơi và sổ địch theo ID canonical. Schema v5 ghi thêm tiến trình nhiệm vụ, đạo cụ đã nhận, phòng đã ghé và sổ thưởng chương. Reader vẫn đọc v1–v4. `PlatformSession` chụp và khôi phục tiến trình. Continue đọc lại layout và nạp bản ghi địch theo phòng. Ô lưu platformer dùng đường dẫn riêng với `CampaignSave`.
