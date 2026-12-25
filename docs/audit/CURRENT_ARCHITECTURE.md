# Kiểm toán kiến trúc hiện tại R5.2.1

## Mốc kiểm toán

Kiểm toán từ `dccc25a92a1aca68305aa6449465df3053ec184d` trên `r5/platformer-overhaul`. Nhánh `r521/architecture-refactor` dùng mốc này để có thể đối chiếu hành vi với bản đã gửi reviewer. Bản chụp cục bộ của ba tệp đang sửa nằm ở `build/r521-refactor/baseline-local`. Trong đó `tools/R4Smoke.java` và `tools/import_r4.py` là sửa đổi của chủ dự án cần giữ riêng. Sửa đổi còn lại là ca replay chọn lớp tại Trại trước khi đổi sang Hầm.

Đã chạy lại `:lwjgl3:installDist :html:standalone`, `R521MotionSmoke`, `R521CombatSmoke`, `CombatSmoke` và `ForgeSmoke`. Cả hai build và bốn smoke suite đều qua. Số đo giữ ở 205,00 px trong 200 ms, đỉnh nhảy 132,55 px và replay 30/60/144 Hz trùng vị trí, camera, thể lực ở 480 tick.

## Luồng thực tế ở mốc gốc

```mermaid
flowchart TD
    D["LWJGL3"] --> G["GearsmithGame"]
    W["GWT / WebGL"] --> G
    G --> P["New Game / Continue R5"]
    P --> E["ExplorationView / Exploration"]
    E --> S["SaveStore và dữ liệu chiến dịch"]
    G --> V["Developer Mode hoặc EXE preview"]
    V --> R["PlatformerView"]
    R --> M["PlatformMotion / PlatformWorld"]
    R --> K["PlatformCombat"]
    K --> C["DungeonEncounter / ClassActions"]
    E --> C
    G --> H["F2 trong shell báo kết quả"]
    H --> J["API bảng điểm / JDBC"]
```

- `:core`, `:lwjgl3` và `:html` là các module client đang được dùng. `:backend` và SQL phục vụ shell kết quả thử nghiệm. Chúng đứng ngoài đường chạy Desktop và Web standalone.
- Chiến dịch cũ R5 quản lý các cờ truyện, cổng level, giao dịch vật phẩm, forge và save. Hai cảnh platformer đang có dùng phiên riêng. F3 đổi cảnh bằng cách tạo lại view và trạng thái. Mốc này không phải một chiến dịch platformer có Continue.
- `PlatformMotion`, `PlatformWorld` và phần lớn mã xác định damage dùng Java. `ClassSkill` đọc JSON libGDX trực tiếp. `R5Hud` đọc `Exploration` và các màn quản lý đọc `ExplorationView`. `R5Audio` đọc `GameSettings`. Quan hệ `scene → ui → scene` và `scene → audio → ui → scene` tạo vòng ở cấp package.
- `PlatformerView` đọc asset, dựng scene, quản lý step, điều phối vật lý và combat, thưởng EXP rồi vẽ. `ExplorationView` vừa là adapter trình bày vừa thực hiện quản lý kho, kinh tế, nhiệm vụ và lưu trạng thái. `DungeonEncounter` giữ AI, đạn, chuỗi hành động, sát thương và nhịp trạng thái trong một lớp.

## Phạm vi dữ liệu và tài nguyên

Giữ nguyên hợp đồng tiến trình, năm chương và ba kết thúc. Dữ liệu collision 19 cảnh từ `R52_LEVEL_LAYOUTS.json` là đề xuất bố trí. Hai cảnh đã render dùng atlas R5.2.1 cùng tài nguyên được phép tái dùng từ R5.1.0. Quy tắc loot, forge, độ bền, cấp mở khóa và checkpoint nằm ở dữ liệu canonical hiện có. Xem [kiến trúc chung](../ARCHITECTURE.md), [QA](../../QA_R521.md) và chỉ mục hợp đồng [R5](../R5_MASTER_CHECKLIST.md).
