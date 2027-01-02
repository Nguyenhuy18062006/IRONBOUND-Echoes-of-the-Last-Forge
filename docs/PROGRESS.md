# Tiến độ thực tế

## Bàn giao khi hết hạn mức

Phạm vi do chủ dự án chốt là `D:\project\GamePixel`. Chỉ thao tác tệp, tài nguyên, backup, công cụ và đầu ra build trong thư mục này. Giữ nguyên kho ngoài project. Dọn đúng phần dư đã xác minh ngay trong workspace. Quy định này thay thế các chỉ thị lưu kho ngoài trong tài liệu bàn giao cũ.

- Mốc trước bàn giao `41fde3ba690f178c5511b9c8185ff751f7bf0a11` đã xác minh trên GitHub. Bốn lớp qua năm chương, 19 cảnh và ba ending bằng replay input. [Đối chiếu save và phase](../build/qa/final-candidate/campaign-saves.log).
- **PASS ứng viên từ clone sạch** của runtime `a82768a`. Build core, Desktop, Web và backend qua. EXE có JVM qua smoke render. Web qua Chơi mới, Tiếp tục và âm thanh ở viewport 1920 px. Backend qua HTTP với H2 in-memory. [Build](../build/qa/final-candidate/build.log) · [EXE](../build/qa/final-candidate/windows/IRONBOUND-R53/IRONBOUND-R53.exe) · [Web](../build/qa/final-candidate/web/index.html) · [HTTP](../build/qa/final-candidate/backend-http.log).
- Đã tìm thấy `IRONBOUND_CHAPTERS_LOADING.zip` tại gốc GamePixel. CRC đạt và SHA-256 là `31d3a037686625b69db8b4bba45361986f4ededca252879ad01793d8755f9ed6`. Có năm PNG 1672×941 và dữ liệu chương. **Chưa nhập.** Bước tiếp theo là đưa đúng năm tranh đã duyệt vào luồng chuyển chương hiện hành. Dùng ID và mô tả di vật từ manifest, giữ preview và lore nháp ngoài runtime.
- Chưa chạy benchmark, chưa nghiệm thu phối âm bằng tai và chưa thử bàn phím trực tiếp trên EXE. Smoke EXE xác nhận vòng render. Input Desktop đã qua bootstrap LWJGL3 bằng replay.
- Đã dọn clone QA M6 và hai hồ sơ Chrome thử riêng. Clone ứng viên còn đầu ra tạm bị khóa tại `backend/build/libs/backend.jar`. Giữ hai gói ứng viên đã xác minh. Sửa đổi và chỉ thị riêng của chủ dự án nằm ngoài staging. [Sổ dọn](../build/qa/final-candidate/checkouts-cleanup.csv).

## M7 · Bốn lớp qua đủ năm chương

**PASS replay input Desktop.** Mỗi lớp bắt đầu từ Chơi mới, dùng vũ khí gốc và ghép các chặng Continue từ save của đúng lớp. Lượt chơi dùng chỉ số và phần thưởng trong game. Các retry tử trận dùng hồi sinh bình thường. Ba lớp bổ sung qua Chương V bằng runtime có nhạc theo chương, replay chạy tắt tiếng.

| Lớp | Kết thúc | Bằng chứng Chương V |
| --- | --- | --- |
| Smith Native | Dập tắt | [Replay](../build/qa/m7-current/smith-ch5-lanes.log) |
| Runebound Native | Khôi phục | [Replay](../build/qa/m7-current/runebound-ch5-lanes.log) |
| Rogue Native | Tái sinh | [Replay checkpoint chiến dịch](../build/qa/f8bfc58-chapter-five/play2.log) |
| Gadgeteer Native | Tái sinh | [Replay](../build/qa/m7-current/gadgeteer-ch5-lanes.log) |

Đối chiếu save cuối từng lớp với 19 scene ID canonical. Mỗi lượt ghi đúng một ending, về Trại sau credits và kết thúc ở 7.239 XP. Trace ghi Người Gác bắt đầu đủ 1.050 HP và đi qua ba phase ở cả bốn lượt. Các fixture Desktop và Web về khóa Tái sinh và tải lại save tiếp tục có bằng chứng riêng. [Đối chiếu save và phase](../build/qa/final-candidate/campaign-saves.log) · [19 scene ID](STORY.md#cảnh-và-nhiệm-vụ-canonical).

## M7 · Khung Web ở viewport rộng

Chrome tái hiện tiêu đề bị che ở 1920 px. Khung chơi trùng ID `game` với iframe bootstrap của GWT. CSS khung chơi làm iframe ẩn nở ra và che phần đầu trang. Đã đổi ID điểm gắn Web, đồng bộ launcher và công cụ QA, thêm kiểm tra tiêu đề nhận được hit-test phía trên iframe.

- **PASS** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`. [Log](../build/qa/web-viewport/build.log).
- **PASS Chrome 1920 px** ở trang phát hành và Developer Mode. Kiểm Chơi mới, Tiếp tục, playback hai track Trại và thao tác Forge. Lượt chuyển save R5 tại 960 px tiếp tục phát đúng track Hầm. [Trang phát hành](../build/qa/web-viewport/production-1920/result.log) · [Forge](../build/qa/web-viewport/forge-1920/result.log) · [Chuyển lưu](../build/qa/web-viewport/legacy-960/result.log).

## M7 · Replay bốn lớp tới cổng chương cuối

Replay Desktop dùng input qua bootstrap phát hành, vũ khí gốc và save do cùng lớp ghi. Các lượt retry hồi sinh từ save tử trận về Trại bằng nút tương tác. Sửa đồ, mua bình và khảm Rune Đất đã nhặt qua giao diện trong game. Bản replay giữ luật game, gồm giới hạn ba lần hồi phục mỗi encounter. Lượt kiểm dùng cửa sổ LWJGL3 ẩn, tắt tiếng.

| Lớp | Mốc đã xác minh |
| --- | --- |
| Rogue Native | **PASS Chương I–V** và Tái sinh từ checkpoint chiến dịch, kế thừa bằng chứng trước đợt hợp nhất runtime. |
| Smith Native | **PASS Chương III–IV** từ save Chương II đã có. Hồi sinh sau thất bại, đánh lại Giám quản 700 HP, mở Thành phố ở cấp 13 và Lò Rèn Cuối ở cấp 16. [Chương III](../build/qa/m7-current/smith-ch3-from-death.log) · [Chương IV](../build/qa/m7-current/smith-ch4-lanes.log). |
| Runebound Native | **PASS Chương III–IV**. Đã hạ Giám quản 700 HP. Sau khi thua hợp đồng Kho Lưu Trữ, quay lại từ save giữ EXP và hoàn tất hai biến thể ở cấp 16. [Chương III](../build/qa/m7-current/runebound-ch3.log) · [Chương IV](../build/qa/m7-current/runebound-ch4-lanes.log). |
| Gadgeteer Native | **PASS Chương II–III**. Sửa vũ khí tại Trại, hoàn thành hợp đồng Rừng Câm từ save 1.328 XP. Hồi sinh và đánh lại Giám quản 700 HP, đạt cấp 13. [Chương II](../build/qa/m7-current/gadgeteer-ch2-aim.log) · [Chương III](../build/qa/m7-current/gadgeteer-ch3-retry.log). |

**PASS fixture** ba ending và Continue trên LWJGL3. Chrome kiểm khóa Tái sinh khi thiếu huy hiệu, quay Trại, xác nhận ending rồi Continue qua credits. Ba lượt chơi ở chỉ số gốc vẫn cần kết quả Chương V riêng. [Dập tắt](../build/qa/m7-current/ending-fixture-0.log) · [Khôi phục](../build/qa/m7-current/ending-fixture-1.log) · [Tái sinh](../build/qa/m7-current/ending-fixture-2.log) · [Chrome](../build/qa/m7-current/web-ending/result.log).

## M7 · Chuyển âm thanh theo chương

Đã sửa luồng platformer thiếu nhạc và âm nền khi đổi cảnh. Bootstrap dùng một bộ trộn âm thanh cho menu và gameplay. Track chọn theo chương của cảnh trong manifest. Qua phòng cùng chương giữ track đang phát. Đổi chương hoặc quay về Trại dùng fade đã định. Về menu kết thúc hai vòng lặp.

- **PASS Desktop OpenAL fixture** `ReviewCampaignAudio` kiểm nhạc và âm nền của Trại cùng năm chương, chuyển phòng cùng chương, fade, thanh Nhạc và SFX. [Log](../build/qa/audio-checkpoint/desktop.log).
- **PASS Chrome** `run_web_smoke.py --production` phát nhạc và âm nền Trại khi Tiếp tục. Lượt `--production-legacy` chuyển save R5 ở Hầm, giữ slot nguồn và phát hai track Chương I. Đây là kiểm playback trong trình duyệt tắt tiếng. [Trại](../build/qa/audio-checkpoint/web-camp/result.log) · [Hầm](../build/qa/audio-checkpoint/web-dungeon/result.log).
- **PASS** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`, đối chiếu 323 tệp runtime và đóng gói EXE QA mới. [Build](../build/qa/audio-checkpoint/build.log) · [Tài nguyên](../build/qa/audio-checkpoint/runtime-assets.log) · [EXE](../build/qa/audio-checkpoint/windows.log).
- **Đã gỡ blocker backend M6.** `.\gradlew.bat --no-daemon :backend:test :backend:bootJar` build thành công, module hiện có `test NO-SOURCE`. Smoke HTTP chạy JAR với H2 in-memory, kiểm `index.html`, `assets.txt`, `GET /api/runs` và 348 tệp static giống đầu ra standalone tại mốc M6. [Gradle](../build/qa/m6-checkpoint/backend-fresh-process.log) · [HTTP](../build/qa/m6-checkpoint/backend-http.log).

Chất lượng phối âm bằng tai và các cổng chơi trước phát hành vẫn đang kiểm.

## Khởi động M7 · Build clone sạch và đóng gói Windows

Đã xác minh GitHub trỏ tới `5c01b9f958acfce6090c46ee51be44c92f56f9a8` sau checkpoint hợp nhất runtime. Lượt kiểm clone sạch dựng từ Git bundle của commit này, dùng cache phụ thuộc Gradle và cây nguồn chỉ gồm tệp tracked.

- **PASS build clone sạch** `:core:r521Regression :lwjgl3:installDist :html:standalone`. Bản clone đóng đủ 323 tài nguyên trên cả hai nền tảng. So với mốc nền, 303/309 tệp chuyển đường dẫn giữ nguyên blob. Sáu JSON còn lại chỉ đổi tham chiếu theo bản đồ di chuyển. [Build](../build/qa/m6-checkpoint/clean-build.log) · [Payload](../build/qa/m6-checkpoint/clean-assets.log) · [So sánh](../build/qa/m6-checkpoint/relocated-assets.log).
- **PASS WebGL bản clone** Chơi mới, chọn lớp, lưu tại Trại và Tiếp tục trên Chrome qua HTTP. [Log](../build/qa/m6-checkpoint/clean-web/result.log).
- **PASS đóng gói và render EXE QA.** Lượt đầu render được nhưng tiến trình thử giữ khóa `core.jar` khi chuyển app-image. Smoke test bây giờ chờ tiến trình con dừng và chỉ ghi PASS sau khi nhả tài nguyên. Đóng gói lại thành công. Đã kiểm lại EXE tại đích sau khi chuyển thư mục. [Đóng gói](../build/qa/m6-checkpoint/clean-windows-retry.log) · [Smoke EXE](../build/qa/m6-checkpoint/clean-windows-verified/exe-smoke.log).
- **Đã dọn đầu ra sinh lại được.** Kiểm kê đầu đợt ghi 8.681.507.894 byte, 14.183 tệp, gồm 462.353.162 byte trong `.git`. Dọn 52.301.009 byte từ `frontend/node_modules`, đầu ra Vite `frontend/build/dist` và cache `.lwjgl`. Lượt xác minh cũng thu hồi 414.035.245 byte staging lỗi và 458.131.787 byte Git bundle tạm sau clone. [Kiểm kê](../build/cleanup-r532-final/m6-pre-release-cleanup-directories.csv) · [Sổ dọn](../build/qa/m6-checkpoint/generated-cleanup.csv).

Còn mở lượt chơi bốn lớp, phối âm, hiệu năng, tranh chương và nghiệm thu cuối. Giữ bản EXE đã chạy và bằng chứng QA khi kiểm tiếp.

## M6 · Hợp nhất runtime platformer

Mốc nền `0ee35f0`. Java/libGDX chạy chiến dịch platformer trên Desktop và Web. Đã chuyển 309 đường dẫn runtime sang nhóm chức năng, giữ ID và thứ tự lớp phủ. Đã gỡ đường khám phá 2,5D, màn F2 trong ứng dụng và shell React/Vite. Mô phỏng ba đợt F2 còn trong source set hồi quy. Bộ đọc và chuyển save R5 vẫn có trong bootstrap. Bản đồ đường dẫn cũ và mới ở [path-map.json](../build/qa/m6-assets/path-map.json).

| Phạm vi | Kết quả |
| --- | --- |
| Core và build hai nền tảng | **PASS** `.\\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`. [Log](../build/qa/m6-checkpoint/gradle.log). |
| Đóng gói tài nguyên | **PASS** `python -X utf8 tools/check_runtime_assets.py --jar frontend/lwjgl3/build/install/lwjgl3/lib/lwjgl3.jar --web frontend/html/build/standalone/assets`. 323 tệp giống byte giữa nguồn, JAR và Web. [Log](../build/qa/m6-checkpoint/asset-verifier.log). |
| Desktop · bootstrap và input | **PASS** `ReviewProduction` với Chơi mới, Tiếp tục, chuyển fixture save R5 và từ chối slot lỗi. Lượt kiểm dùng cửa sổ LWJGL3 ẩn, tắt tiếng. [Chơi mới](../build/qa/m6-checkpoint/desktop-new.log) · [Chuyển lưu](../build/qa/m6-checkpoint/desktop-legacy.log). |
| Web · render và input | **PASS** `run_web_smoke.py --production` và `--production-legacy` qua `index.html` trên Chrome WebGL. Kiểm lưu nguồn nguyên vẹn và Tiếp tục sau tải lại. [Chơi mới](../build/qa/m6-checkpoint/web-new/result.log) · [Chuyển lưu](../build/qa/m6-checkpoint/web-legacy/result.log). |
| Backend | **PASS** `:backend:processResources` đưa Web standalone vào static và `-PapiOnly` dọn đầu ra static. **BLOCKED** `:backend:test :backend:bootJar` do thiếu Spring Boot 4.0.7 trong cache và kết nối Maven bị từ chối. [Static](../build/qa/m6-checkpoint/backend-static.log) · [API](../build/qa/m6-checkpoint/backend-api-only.log) · [Maven](../build/qa/m6-checkpoint/backend-online.log). |

Còn mở M7 gồm ba lượt chơi Smith, Runebound và Gadgeteer, nghe phối âm, đo hiệu năng, build clone sạch và chạy EXE phát hành. Tranh chương đang dùng tài nguyên có sẵn. Tra Downloads và Google Drive chưa thấy `IRONBOUND_CHAPTERS_LOADING.zip`. Công cụ và tài liệu riêng của chủ dự án cùng file chỉ thị cục bộ được giữ ngoài commit.

## Tải chương và bản Windows QA

Kế thừa `2d766ad`. Lần đầu vào một chương, game vẽ tranh nền runtime và dòng “Đang tải…” trước khi nạp phòng ở frame tiếp theo. Qua lại phòng hoặc ghé lại chương dùng fade ngắn. Thẻ tải hiện dùng tranh có sẵn trong lúc chờ `IRONBOUND_CHAPTERS_LOADING.zip`.

- **PASS Desktop fixture** mở Hầm và Thành phố, giữ input khi nạp, kể cả cổng và Continue. Thành phố ghé lần hai không phát lại thẻ. Mẫu từ nhận cổng đến frame nhận input là 266 ms ở Hầm và 528 ms ở Thành phố. [Log](../build/qa/f8bfc58-loading) · [Ảnh](../build/qa/f8bfc58-loading/desktop-final/chapter-loading.png).
- **PASS WebGL** mở Thành phố, Continue và về Trại. Log console ghi một lần tải 160 ms. **PASS `index.html`** chuyển fixture R5 đã dọn Hầm vào platformer, giữ slot nguồn và Continue sau tải lại. [Tải chương](../build/qa/f8bfc58-loading/web-final) · [Chuyển lưu](../build/qa/f8bfc58-production/web-legacy).
- **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone` và `git diff --check`. [Build](../build/qa/f8bfc58-loading/build-verified.log).
- **PASS đối chiếu tài nguyên** 323 tệp runtime giống byte giữa nguồn, JAR Desktop và Web. [Log verifier](../build/qa/f8bfc58-loading/runtime-assets.log).
- **PASS EXE khởi chạy và render.** Dựng app-image QA mới với JVM đi kèm từ luồng mặc định. Sau khi bản mới chạy, đã dọn 319 tệp app-image QA của lượt trước, tổng 414.115.295 byte. [EXE QA hiện hành](../build/qa/f8bfc58-loading/windows/IRONBOUND/IRONBOUND.exe) · [Log smoke](../build/qa/f8bfc58-loading/exe/exe-smoke.log).

**Còn mở trước phát hành.** Kiểm toàn chiến dịch với Smith, Runebound và Gadgeteer, nghe phối âm, đo hiệu năng và tích hợp bộ tranh tải đã duyệt. Gộp cây asset và gỡ luồng lịch sử sau khi xác minh các công cụ và dữ liệu còn phụ thuộc. Bộ duyệt tự động chặn push và yêu cầu chủ dự án xác nhận trực tiếp đích GitHub cùng mã nguồn gửi đi. Các checkpoint đang ở local.

## Đường chạy mặc định Desktop và Web

Kế thừa `ee4ddc1`. Launcher Desktop và `index.html` dùng cùng gameplay platformer và giữ chuỗi phim mở đầu, chọn lớp, thức tỉnh và hướng dẫn. Tiếp tục đọc slot platformer v1–v5. Nếu slot này chưa tồn tại, game kiểm bản R5, ghép các ID địch theo manifest, chuyển cờ, đạo cụ, vật phẩm, trang bị, xu và EXP rồi ghi slot platformer khi chọn Tiếp tục. Tệp R5 nguồn được giữ riêng. Slot platformer lỗi bị từ chối để người chơi có thể kiểm tra tệp hiện hành.

- **PASS thao tác Desktop** Chơi mới, chọn Runebound, lưu Trại, đóng và Continue. Kiểm một save R5 của lượt QA cũ và một fixture đã dọn Hầm, xác minh lớp, cảnh, XP, xu, túi, địch đã hạ và tệp nguồn. [Log](../build/qa/f8bfc58-production) · [Lệnh chạy](../tools/qa/README.md#đường-chạy-mặc-định).
- **PASS render và input Web** từ `index.html`, gồm intro, thức tỉnh, save mới và Continue sau khi tải lại trang. [Log và ảnh](../build/qa/f8bfc58-production/web).
- **PASS build** `:core:r521Regression :lwjgl3:installDist :html:standalone`. **PASS khởi chạy và render** với app-image `IRONBOUND.exe` có JVM đi kèm, không truyền cờ launcher. [Build](../build/qa/f8bfc58-production/build-final.log) · [Log smoke](../build/qa/f8bfc58-production/exe/exe-smoke.log).

**Còn mở.** Loading chuyển chương, nghe phối âm, nghiệm thu toàn chiến dịch cho Smith, Runebound và Gadgeteer, kiểm hiệu năng và hợp nhất cây asset/legacy. EXE ở trên là đầu ra QA.

## Ba nhiệm vụ cá nhân và hậu truyện

Kế thừa `5543553`. Nối dữ liệu nhiệm vụ của Runebound, Rogue và Gadgeteer vào đúng lính gác, thương nhân và lò rèn ở Trại. Mỗi nhiệm vụ lưu lựa chọn, danh hiệu và thưởng một lần. Nút tương tác thông thường mở dịch vụ ngay cả khi nhiệm vụ đang chờ trả. Hậu truyện dùng các đoạn văn bản canon tương ứng với nhiệm vụ đã hoàn tất.

**PASS Desktop fixture** từ save thắng Chương V, đi qua cả ba đối thoại, XP, xu, lựa chọn, dịch vụ NPC sau khi trả và bốn trang hậu truyện. **PASS WebGL input** cho Lời Thề Của Người Gác, xác minh cờ và 60 XP một lần. **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone`. [Bằng chứng](../build/qa/f8bfc58-companions) · [Lệnh replay](../tools/qa/README.md#nhiệm-vụ-cá-nhân).

## Chương V · Người Gác và ba kết thúc

Kế thừa `f3db0e1`. Platformer mở 19/19 cảnh. Chương V nối `last_forge_entry`, `last_forge_defense` và `ember_core_arena`. Cổng đấu trường hiển thị điều kiện cấp 18, sau khi ngắt relay có thể về Trại làm hợp đồng. Phòng Ember Core dùng tranh nền và sprite lõi hiện có. Người Gác có cảnh phim mở đầu và chốt thử lại ở trước cổng. Bảng lựa chọn cho phép quay về Trại lấy vật chứng. Xác nhận mới ghi một kết thúc vào save. Continue ở đấu trường sau xác nhận mở lại hậu truyện, hoàn tất credits lưu nhân vật ở Trại và về menu.

| Phạm vi | Kết quả |
| --- | --- |
| Desktop, chiến dịch | **PASS replay input LWJGL3.** Rogue Native Continue từ save Chương IV ở 5.014 XP, sửa súng và mua bình qua giao diện, vượt tiền sảnh và hành lang, chơi hai biến thể Tuần Tra Lò Rèn Cuối, vào đấu trường với 6.539 XP. Người Gác bắt đầu với 1.050 HP, đi qua ba phase. Thắng và chọn Tái sinh từ đủ năm vật chứng đã lấy ở các lượt trước. Save khi về menu có 7.239 XP. [Replay, ảnh và save](../build/qa/f8bfc58-chapter-five/play2). |
| Desktop, kết thúc | **PASS fixture LWJGL3** cho khóa cấp 18, hai đợt mỗi hợp đồng, giao dịch xác nhận Dập tắt, Khôi phục, Tái sinh, Continue và credits. Ca fixture đặt trước vị trí và HP địch. [Các log](../build/qa/f8bfc58-chapter-five) · [Lệnh chạy](../tools/qa/README.md#chương-v-platformer). |
| Web | **PASS render và input Chrome.** Từ bản sao save QA tại đấu trường, thử khóa Tái sinh khi thiếu huy hiệu và quay về Trại. Nạp lại đủ vật chứng, xác nhận Tái sinh, tải lại trang, Continue hậu truyện và credits. [Log và ảnh](../build/qa/f8bfc58-chapter-five/web). |
| Build | **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone`. [Log](../build/qa/f8bfc58-chapter-five/build-final.log). Replay chạy tắt tiếng. |

**Tiếp theo.** Hoàn thiện ba nhiệm vụ cá nhân và hậu truyện tương ứng, luồng Chơi mới/Tiếp tục mặc định, chuyển đổi save R5, loading, kiểm nghe và bốn lớp trước phát hành.

## Chương IV · Thành phố không tiếng búa

Kế thừa `c241e5f`. Platformer mở 16/19 cảnh. Quản thư tại Trại mở `city_street` cho save đủ chìa dẫn năng lượng và cấp 13. Tuyến tiếp tục qua `city_workshop` và `memory_archive`. Cảnh phim thân phận Smith chỉ chạy khi kho ký ức đã dọn địch và đủ ba thao tác với khoang, bảng giải mã và máy chiếu. Xem hoặc bỏ qua đều ghi cờ, mở lối về Trại và nhận Tinh thể Ký ức một lần. Kho dùng nền `bg.memory_archive` đã đóng gói.

| Phạm vi | Kết quả |
| --- | --- |
| Desktop | **PASS fixture LWJGL3** cho cổng khóa, vật chứng, kích hoạt thiết bị, lưu cờ sau khi bỏ qua phim và thưởng ở Trại. [Log fixture](../build/qa/f8bfc58-chapter-four/desktop2.log). **PASS replay input** Rogue Native từ save thật sau Chương III, hạ địch ở HP gốc, chơi cả hai biến thể hợp đồng Kho Lưu Trữ. XP 3.419 → 3.934 → 4.474 → 5.014, vượt ngưỡng cấp 16 là 4.875. [Log và save](../build/qa/f8bfc58-chapter-four/play1.log) · [Cách chạy](../tools/qa/README.md#chương-iv-platformer). |
| Web | **PASS render và input Chrome** mở Thành phố qua quản thư từ bản sao save cấp 13, Continue trong phố và về Trại bằng cổng. [Log và ảnh](../build/qa/f8bfc58-chapter-four/web2). |
| Build | **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone`. Replay chạy tắt tiếng. [Log build](../build/qa/f8bfc58-chapter-four/build.log). |

**Tiếp theo.** Dùng save cấp 16 để chuyển ba cảnh Lò Rèn Cuối Cùng, kiểm cổng cấp 18, Người Gác và ba kết thúc. Còn nghiệm thu âm thanh, loading và luồng phát hành.

## Chương III theo input

Kế thừa checkpoint local `e1f3cbb`. Replay Rogue Native tiếp tục từ save Trại cấp 9 của tuyến Rừng Câm, sửa súng bằng giao diện Forge và đi qua bốn cảnh mỏ. Đã lấy ký ức ở Hành lang áp suất, làm nguội nhánh phụ, lấy Rune Băng cùng bộ sửa chữa, hạ Giám quản Lò Nung từ 700 HP, lấy chìa và nhận thưởng khi về Trại. XP từ 1.658 lên 2.565 qua tuyến mỏ, rồi 2.992 và 3.419 sau hai lượt hợp đồng Tro Đỏ (427 XP mỗi lượt). Save kết thúc ở Trại, cấp 13, đủ cờ và ngưỡng 3.270 XP đi Chương IV. **PASS input LWJGL3**, dùng save từ lượt chơi trước và thao tác game, không bố trí HP hay dịch chuyển. [Log và save](../build/qa/f8bfc58-mine-play) · [Lệnh replay](../tools/qa/README.md#chương-iii-platformer).

## Chương II theo input và lát cắt Chương III

Kế thừa `9ad33de9c51be7b517c557253ca433ae9fb9654a` đã xác minh trên GitHub. Platformer mở 13/19 cảnh, thêm `mine_entry`, `mine_pressure_hall`, `mine_cooling_station` và `mine_boss`. Cổng mỏ dùng cờ Grove Sentinel và cấp 9. Van làm nguội tắt cả hai bẫy của nhánh phụ qua cờ `coolant_flow_restored`. Thông số bẫy nhiệt dùng vùng va chạm và thời gian báo chiêu cùng chuẩn với hơi nóng Chương I. Bẫy ở hành lang tắt sau khi điều áp và dọn phòng.

| Phạm vi | Kết quả |
| --- | --- |
| Chương II ở chỉ số gốc | **PASS replay input LWJGL3.** Rogue Native Continue từ lượt Chương I có phòng bí mật. Một lượt đi qua Nhà kính và ghi save thật tại cửa Sentinel, lượt tiếp theo Continue từ save đó và hạ Sentinel đủ 520 HP. Nhặt tọa độ, xem ký ức bằng thao tác game và thắng một hợp đồng Rừng Câm. XP 1.328 → 1.658, đủ ngưỡng 1.620 mở Mỏ Tro Đỏ. [Đường đi](../build/qa/f8bfc58-forest-play/route.log) · [Sentinel và hợp đồng](../build/qa/f8bfc58-forest-play/resume-muted.log). |
| Chương III trên Desktop | **PASS fixture LWJGL3.** Mở cổng từ save cấp 9. Kiểm xe quặng và vật chứng, bẫy ở ba phòng, van tắt nhiệt trên hai tầng, Rune Băng và bộ sửa chữa, chìa dẫn năng lượng sau boss, ký ức và thưởng tại Trại. Ca này bố trí vị trí và HP địch. [Log](../build/qa/f8bfc58-chapter-three/desktop.log). |
| Chương III trên Web | **PASS render và input Chrome.** Mở tuyến mỏ qua lính gác, lưu và tiếp tục ở `mine_entry`, qua cổng về Trại. [Log và ảnh](../build/qa/f8bfc58-chapter-three/web). |
| Build và tài nguyên | **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone` và `git diff --check`. Trình kiểm asset xác nhận 323 tệp runtime trên Desktop và Web. Các replay này kiểm thao tác và render ở chế độ tắt tiếng. [Build](../build/qa/f8bfc58-chapter-three/build.log) · [Lệnh chạy](../tools/qa/README.md#chương-iii-platformer). |

**Tiếp theo.** Chơi toàn Chương III ở chỉ số gốc và kiểm hợp đồng Mỏ Tro Đỏ trước cổng cấp 13. Còn sáu cảnh Chương IV–V, ba kết thúc, nghe phối âm, tranh loading và luồng phát hành.

## Chương I theo input và lát cắt Chương II

Kế thừa checkpoint `ccec8ae1753529c1ec2444f6ba24da9b3f3aa78f` đã xác minh trên GitHub. Platformer hiện chuyển được 9/19 cảnh. Chương II mở `forest_entry`, `forest_relay_path`, `forest_glasshouse` và `forest_boss` qua lính gác tại Trại. Lối nhà kính là nhánh tùy chọn. Đã nối vật chứng trạm dẫn, tọa độ sau Grove Sentinel, ký ức và thưởng khi về Trại. Dùng tranh nền đã đóng gói cho nhà kính và đấu trường. Bào tử dùng thông số mô phỏng trong layout và đèn cảnh báo. Trạng thái relay đã kích hoạt dùng biến đổi màu của sprite có sẵn.

| Phạm vi | Kết quả |
| --- | --- |
| Chương I ở chỉ số gốc | **PASS replay input LWJGL3.** Hai lượt Rogue Native từ menu Chơi mới hạ Cai Ngục đủ 330 HP và hoàn thành hợp đồng Hầm Sắt. Tuyến chính 337 → 549 XP. Tuyến phòng bí mật 382 → 594 XP, lấy cả bản thiết kế và huy hiệu. Không dùng dịch chuyển, HP bố trí sẵn hay phím developer. [Tuyến chính](../build/qa/f8bfc58-playthrough/main-3.log) · [Tuyến bí mật](../build/qa/f8bfc58-chapter-two/lore.log). |
| Chương II trên Desktop | **PASS fixture LWJGL3.** Dùng save cấp 5 từ lượt chơi thật để đi qua bảng lính gác. Bố trí vị trí và HP địch để kiểm bốn cảnh, bào tử, khóa cổng, Rune Đất tùy chọn, tọa độ, ký ức và ấn rèn. [Log](../build/qa/f8bfc58-chapter-two/desktop.log). |
| Chương II trên Web | **PASS render và input Chrome.** Mở tuyến từ bảng lính gác bằng save cấp 5, lưu ở `forest_entry`, Continue và đi cổng về Trại. [Log và ảnh](../build/qa/f8bfc58-chapter-two/web). |
| Hồi quy và build | **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone` và `git diff --check`. [Build](../build/qa/f8bfc58-chapter-two/build.log) · [Lệnh replay](../tools/qa/README.md#chương-ii-platformer). |

**Tiếp theo.** Chơi toàn Chương II và hợp đồng Rừng Câm ở chỉ số gốc, đối chiếu cổng cấp 9, sau đó chuyển Chương III. Còn nghiệm thu mỹ thuật bào tử và relay, phối âm, 10 cảnh Chương III–V, ba kết thúc và đường chạy phát hành. Tra lại Google Drive đã kết nối không thấy `IRONBOUND_CHAPTERS_LOADING.zip`.

## Rà soát sau `f8bfc58` · Hồi sinh, hợp đồng Hầm Sắt và Rune

Mốc nền tại `f8bfc583aa1952876c60cd0180af4258824a0edc`, nhánh `r521/architecture-refactor`. Đã đối chiếu SHA trên GitHub. Kế thừa bản vá hồi sinh đang có trong worktree và giữ sáu chỉnh sửa riêng trong hai tài liệu lịch sử cùng các công cụ R4 và tích lực. Ba chỉ thị cục bộ để ngoài commit.

| Phạm vi | Kết quả |
| --- | --- |
| Hồi sinh Cai Ngục | **PASS mô phỏng và fixture LWJGL3.** Qua cửa khi còn sống giữ 40/330 HP. Đòn chí tử ghi trạng thái tử trận. Continue mở lại trạng thái đó, phím R đưa về chốt đã dọn ngoài đấu trường và Cai Ngục trở về 330 HP. Mô phỏng kiểm thêm hồi sinh tại Trại và giữ vật chứng chưa nhặt sau khi thắng. |
| Hợp đồng Hầm Sắt | **PASS mô phỏng và fixture Desktop.** Hai biến thể đi qua bảng ở Trại. Bản sao chiến đấu tách khỏi trạng thái Hành lang giam giữ. Rút lui và tử trận không nhận thưởng hợp đồng. Dọn hai đợt nhận 212 XP, 10 xu và 1 sắt vụn một lần. Dữ liệu kiểm đủ mười biến thể và hệ số giảm thưởng. Bốn hợp đồng ở các chương sau chờ cảnh tương ứng được chuyển. |
| Cổng cấp 5 | **PASS mô phỏng.** Tuyến Chương I cho 337 XP, cộng bản thiết kế lên 382 XP. Một hợp đồng hợp lệ đưa hai tuyến lên 549 hoặc 594 XP, qua mốc 530. Lính gác và quản thư mở bảng tuyến từ dữ liệu chiến dịch. Chương II chưa bật trong checkpoint này. |
| Rune Lửa | **PASS mô phỏng, Desktop và WebGL.** Phím 3 theo binding hiện hành. Ca mô phỏng đại diện bốn lớp và ba họ vũ khí, kiểm hụt, trúng, tiêu hao Ember, độ bền và Continue. Replay chạy hiệu ứng trên cả hai nền tảng và kiểm giá trị hồi chiêu trong save Web. Còn nghiệm thu các Rune tùy chọn, âm thanh và trình bày. |
| Build và render | **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone` và `git diff --check`. Chrome qua HTTP kiểm Continue v5, cửa phòng ẩn, bảng hợp đồng, lượt vào rồi rút lui và Rune. Kịch bản Chrome với save fixture chạy riêng khỏi lượt mở đầu. [Build và log QA](../build/qa/f8bfc58-rune) · [Lệnh chạy](../tools/qa/README.md#chương-i-platformer). |

**Còn mở ở mốc này.** Lượt Chương I và hợp đồng bằng input ở chỉ số gốc, 14 cảnh Chương II–V, các kết thúc, Save/Continue mặc định và bản phát hành. Các ca tích hợp ở trên dùng trạng thái hoặc vị trí bố trí riêng. Tìm `IRONBOUND_CHAPTERS_LOADING.zip` trong workspace, Downloads và kho lịch sử chưa thấy tệp để nhập.

**Dung lượng baseline.** 8.150.125.695 byte gồm 472.940.972 byte tracked, 7.215.807.805 byte ignored, 133.289 byte untracked và 461.243.629 byte `.git`. Không có điểm chuyển hướng được duyệt qua. [Kiểm kê cục bộ](../build/qa/f8bfc58-review/workspace-baseline.json).

## R5.3.2 · Đối chiếu chỉ thị Forge bổ sung

Kế thừa giao diện tại `f955dc8` và checkpoint Chương I `ad0a667`. Đối chiếu bố cục, hai mặt chữ, năm tab và kết quả xem trước với chỉ thị Forge do chủ dự án gửi. Bản audit bổ sung ca replay trên UI và ô lưu riêng, dùng nguyên liệu, chi phí, chỉ số, điều kiện và RNG từ model hiện hành.

| Phạm vi | Kết quả |
| --- | --- |
| Desktop | **PASS** `ReviewControls532 forge-late` ở 960×540, 1280×720 và 1920×1080. Tiến hóa búa giữ ô trang bị, chế rồi gắn một ấn bảo hộ, khảm Rune vào búa đã tiến hóa và Continue v5. Đối chiếu nguyên liệu và xu sau mỗi giao dịch. Ca dùng cờ chương và seed bố trí riêng. [Log và ảnh](../build/qa/r532-final/forge-audit). |
| WebGL | **PASS** `run_web_smoke.py --forge-save` ở viewport 960, 1280 và 1920 px. Chrome qua HTTP nhận fixture v5, kiểm trước/sau cường hóa và sửa, trạng thái đã gắn ấn, tháo Rune và số liệu ghi trong save. Mở xác nhận giữ nguyên bản lưu. Ca Forge từ túi khởi đầu cũng chạy ở 960 px để kiểm thiếu nguyên liệu, cuộn và năm tab. [Log và ảnh](../build/qa/r532-final/forge-audit/web-equipped-960) · [Cách chạy](../tools/qa/README.md#rpg-trại-tro-tàn). |
| EXE Windows | **PASS khởi chạy/render** bằng app-image QA dựng từ bản Desktop hiện hành và JVM đi kèm. Input Forge được kiểm trong replay LWJGL3. [Log](../build/qa/r532-final/forge-audit/exe/exe-smoke.log). |
| Native tích lực | **PASS nhả và gây sát thương** với bốn lớp trong phòng thử dùng tọa độ bố trí riêng. Runebound hụt ở fixture đầu, ghi HP 36 → 9 khi dời mục tiêu vào tầm. Giữ nguyên luật tầm đánh. [Trace `native-charge-*`](../build/qa/r532-final/m4-projectiles). |

Đã bỏ app-image QA và class sinh riêng sau khi kiểm, tổng 333 tệp và 414.342.153 byte. Giữ bản Windows hiện hành, ảnh và log nghiệm thu, dữ liệu lưu cùng các thay đổi riêng. Cổng M4 vẫn còn đối chiếu pose/socket của đòn phóng Native và kỹ năng, âm thanh và hiệu năng dưới tải. Cổng M5 còn tuyến Chương II–V, phần hội thoại, loading và ba kết thúc. M6–M7 tiếp tục chờ chiến dịch.

## R5.3.2 · M5, tuyến Chương I platformer

Kế thừa `562fdc8`. Bản thử mở thêm `holding_hall`, `secret_vault` và `jailer_arena`. `PlatformSceneData` đối chiếu đủ 19 ID cảnh, chỉ số đạo cụ, vị trí địch và điều kiện cổng với manifest gốc. Save v5 thêm sổ cờ truyện, phòng đã ghé, đạo cụ và thưởng chương. Reader tiếp tục nhận v1–v4.

| Hạng mục | Kết quả |
| --- | --- |
| Chương I | Nối cờ dọn Hầm, cần gạt, chìa khóa, phòng ẩn, Cai Ngục, Mảnh Tàn Lửa, ký ức và phần thưởng tại Trại. Chọn vị trí mảnh thưởng trên sàn đấu và thông số thử cho hai bẫy dựa trên layout có sẵn. Vùng cảnh báo và sát thương của bẫy chạy cùng đồng hồ mô phỏng. Pose động của chông chờ đợt đối chiếu art. |
| Mô phỏng | **PASS** `:core:r521Regression`. Kiểm đủ 19 layout, từ chối layout bỏ điều kiện cổng, bẫy chỉ gây sát thương sau báo chiêu và không đánh xuyên tầng. |
| Desktop | **PASS render và thao tác với fixture.** `ReviewChapterOne` thử năm cảnh, hai bẫy thật, cổng khóa, hai vật chứng nhánh ẩn, bỏ qua ký ức, đóng và mở lại phiên từ save v5, nhận ấn rèn và xu một lần. Ca này đặt trước tọa độ và trạng thái địch. [Log](../build/qa/r532-final/m5-chapter1/runtime-verified/result.log) · [Cách chạy](../tools/qa/README.md#chương-i-platformer). |
| WebGL | **PASS render và thao tác với fixture.** Chrome qua HTTP kiểm tiếp tục save v4, nghỉ tại Trại, nạp save v5 của lượt Desktop, đi qua cửa phòng ẩn với phím A/F và lưu lại đúng cờ truyện. [Log và ảnh](../build/qa/r532-final/m5-chapter1/web-verified). |
| Build và tài nguyên | **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone`. JAR Desktop và Web cùng có 323 tệp runtime. Replay Rogue Magic ở chỉ số gốc qua lại tuyến hai phòng với 54 XP. [Build](../build/qa/r532-final/m5-chapter1/build-verified.log) · [Runtime](../build/qa/r532-final/m5-chapter1/runtime-assets.log) · [Replay](../build/qa/r532-final/m5-chapter1/opening-regression/result.log). |

Đã đối chiếu DOCX truyện nguồn với `r5/assets.json` và layout. **Còn mở** lượt chơi Chương I ở chỉ số chuẩn, hội thoại NPC đầy đủ, các hợp đồng săn quái để đạt cấp mở Chương II, 14 cảnh còn lại và ba kết thúc trong platformer. Cây tài nguyên và luồng R5.1 tiếp tục phục vụ các chương chưa chuyển. M6 và M7 chờ hoàn thành chiến dịch. `IRONBOUND_CHAPTERS_LOADING.zip` vẫn chưa có bản đọc được ở các vị trí đã kiểm tra.

## R5.3.2 · M4, hình học vật phóng mặt đất

Kế thừa `f955dc8`, `da96284` và `bafd9f4` sau mốc bàn giao `c38c7f9`. Forge đã có năm nghiệp vụ và bằng chứng bên dưới. Chủ dự án đã cung cấp nội dung chỉ thị Forge trong phiên này để đối chiếu nghiệm thu.

- Bow, Magic và ba nhịp Rogue Native dùng điểm nhả từ frame đang vẽ cho mô phỏng và VFX. Đạn hạ góc về quái thấp trước mặt trên cùng sàn, kể cả khi quái áp sát ngay dưới nòng. Va chạm quét theo đường bay, kiểm tường và bục. Hai viên Rogue giữ ID riêng và dùng chung điểm nhả của pose một nòng.
- **PASS mô phỏng và build Desktop/Web** với `:core:r521Regression :lwjgl3:installDist :html:standalone`. Ca mới kiểm hai hướng, áp sát, ngoài tầm, quái sau lưng, khác tầng, tường và mục tiêu lộ thân phía trên vật cản. [Build](../build/qa/r532-final/m4-projectiles/build-final.log).
- **PASS gameplay Desktop 9/9 tổ hợp bị ảnh hưởng.** `ReviewOpeningPlay` chạy bốn lớp Bow, bốn lớp Magic và Rogue Native qua Trại–Hầm–Trại. Mỗi lượt hạ ba chuột ở HP gốc, nhận đúng 54 XP và nghỉ hồi HP tại Trại. Ba Native còn lại kế thừa ma trận bên dưới. [Replay và ảnh](../build/qa/r532-final/m4-projectiles).
- **PASS 32/32 replay Desktop** Bow và Magic đánh thường, tích lực ở hai hướng. `R531ReviewCapture --ground-release` đối chiếu frame, socket, điểm xuất phát mô phỏng và điểm VFX. [Replay `final-ground-*`](../build/qa/r532-final/m4-projectiles).
- **PASS render và input Chrome WebGL.** `python -X utf8 tools/qa/run_web_smoke.py --air-bow --output build/qa/r532-final/m4-projectiles/final-web-air`. Chrome qua HTTP chọn cung, nhảy và nhả chuột. [Log](../build/qa/r532-final/m4-projectiles/final-web-air/result.log).
- **Đợt nghiệm thu cuối:** rà pose và VFX của tích lực/đòn trên không Rogue Native, kỹ năng phóng và bình Gadgeteer, đối chiếu âm thanh, hiệu năng và trình bày ở các cảnh chiến dịch. Các ca cũ có bằng chứng ở từng checkpoint bên dưới.

Bước kế tiếp của M5 là nối Chương I qua `holding_hall`, `secret_vault` và `jailer_arena`. Dữ liệu có 19 ID cảnh trùng giữa `r521/layouts.json` và `r5/assets.json`. Các trận Jailer, Grove Sentinel và Furnace Overseer có phần thưởng `afterClear` trong hợp đồng gốc nhưng proposal layout chưa có vị trí. Cần ghép phần thưởng, điều kiện cổng và ký ức trước khi bật các cảnh này. Gói loading chuyển chương vẫn cần đối chiếu bản nguồn. Sáu chỉnh sửa riêng và hai chỉ thị cục bộ giữ ngoài commit.

## R5.3.2 · M4, Lò Rèn Tro Tàn

- Giao diện ba cột theo concept, dùng nền, icon, khung và hai font runtime. Năm tab độc lập gồm Rèn mới, Cường hóa, Sửa chữa, Bảo hộ và Khảm Rune. Số lượng nguyên liệu, giá, trang bị, cấp yêu cầu nếu có, độ bền và xác suất lấy từ model hiện hành.
- Bản xem trước dùng cùng công thức chỉ số với trang bị. Hiển thị kết quả dự kiến khi thành công, xác suất tới 0,01%, số lần hụt và nguy cơ mất đồ. Khung xác nhận chặn nhấn lặp và kiểm lại công thức trước khi trừ tiền. Nút Hủy giữ nguyên save và RNG.
- **PASS mô phỏng** `:core:forgeSmoke :core:r521CombatSmoke`. Kiểm cả năm nghiệp vụ, kết quả an toàn/phá hủy/pity, dữ liệu xem trước, phiếu xác nhận cũ, khóa chương/lớp, túi rỗng, giới hạn hạng, sửa đồ còn giữ ở 0 độ bền và sáu cấu hình vũ khí. Ca này dùng dữ liệu thử có kiểm soát.
- **PASS Desktop** 960×540, 1280×720 và 1920×1080. Replay kiểm chuột, cuộn, xác nhận, hủy, cường hóa và sửa chữa qua màn chơi thật, sau đó đọc file save riêng để so kết quả. [Bằng chứng](../build/qa/r532-final/m4-forge) · [Cách chạy](../tools/qa/README.md#rpg-trại-tro-tàn).
- **PASS WebGL** ở cửa sổ trình duyệt rộng 960, 1280 và 1920 px. Canvas giữ 960×540. Chrome qua HTTP kiểm bấm trực tiếp năm tab, cuộn danh sách và từ chối cường hóa thiếu nguyên liệu, bản lưu giữ nguyên. [960](../build/qa/r532-final/m4-forge/web-final-960/result.log) · [1280](../build/qa/r532-final/m4-forge/web-final-1280/result.log) · [1920](../build/qa/r532-final/m4-forge/web-final-1920/result.log).
- **PASS build Desktop/Web** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`. [Build](../build/qa/r532-final/m4-forge/build-final.log). Dọn 9.679.360 byte gồm ảnh trùng của hai lượt Web sơ bộ và class của công cụ QA. Đóng gói EXE mới **NOT RUN** theo thứ tự phát hành đã điều chỉnh.

Theo điều chỉnh của chủ dự án, chốt Forge và lỗi gameplay nghiêm trọng còn lại của M4. Khi bốn lớp hoạt động ổn định, tiếp tục chiến dịch M5 theo từng chương. Các lỗi thẩm mỹ và tinh chỉnh hiệu ứng được ghi backlog để rà tập trung sau khi tuyến truyện hoàn chỉnh. Đóng gói EXE/Web và nghiệm thu toàn diện ở mốc phát hành.

Bước tiếp theo là nối điểm nhả thực vào mô phỏng và cho đạn hướng xuống quái thấp cùng tầng trước mặt theo lựa chọn của chủ dự án. Chỉ chạy lại các case bị ảnh hưởng và hồi quy lõi bốn lớp. Gói `IRONBOUND_CHAPTERS_LOADING.zip` chưa tìm thấy ở đường dẫn Downloads được chỉ định hoặc trong Drive đã kết nối. Đối chiếu lại nguồn khi đến phần loading M5. Sáu chỉnh sửa riêng và hai file chỉ thị vẫn nằm ngoài commit.

## R5.3.2 · M4, frame nhả mặt đất và đòn địch

- **PASS 32/32 replay Desktop.** Bốn lớp dùng Bow và Magic, bắn thường và tích lực ở hai hướng. VFX nằm đúng điểm nhả đã đo trên các frame 10/14 của Bow và 26/30 của Magic. [Lệnh](../tools/qa/README.md#frame-nhả-bowmagic-mặt-đất) · [Frame và trace](../build/qa/r532-final/m4-ground).
- **PASS mô phỏng chín loại địch.** `ReviewEnemyAttacks` ghi cả đòn chính/phụ. Guardian bắt đầu ở 1.050 HP, chạy đủ ba phase và có hai nhịp `final.double`. Đây là phòng mô phỏng, người chơi dùng cấp bố trí cho từng địch. [Log](../build/qa/r532-final/m4-ground/enemy-attack-simulation.log).
- **PASS build/hồi quy và WebGL.** `:core:r521Regression :lwjgl3:installDist :html:standalone`, tiếp theo `run_web_smoke.py --air-bow` kiểm hồi quy cung trên không. Đối chiếu trực tiếp frame nhả mặt đất trên Web **NOT RUN**. [Build](../build/qa/r532-final/m4-ground/build.log) · [Web](../build/qa/r532-final/m4-ground/web-air-bow).

Vật phóng mặt đất vẫn dùng điểm phát mô phỏng cũ. Chủ dự án chọn hướng đạn xuống quái thấp cùng tầng trước mặt ngay khi nhả. Đây là bước tiếp theo cho hình học va chạm. Ưu tiên mới trong M4 là giao diện Lò Rèn Tro Tàn theo ảnh tham chiếu và năm nghiệp vụ hiện có.

## R5.3.2 · M4, RPG tại Trại Tro Tàn và lối vào Hầm

Kế thừa `c38c7f9` trên `r521/architecture-refactor`. Tab mở túi đồ và trang bị. F tại lò rèn, quầy hoặc NPC thương nhân và kho mở các bảng dùng chung với chiến dịch. `PlatformRpg` dùng danh mục, công thức, độ bền và kinh tế R5. Ba loại trang bị vũ khí đổi bộ đòn theo họ. Cờ ghé lò rèn và cửa hàng hiện trong nhật ký. Thu nhật ký Hầm nhận một vật phẩm `journal` theo manifest và giữ nguyên luật thưởng 54 EXP của ba địch.

| Phạm vi | Kết quả |
| --- | --- |
| Mô phỏng RPG | **PASS** trang bị, chuyển đồ, giá mua/bán, rèn thành công, xác nhận lặp, nguyên liệu trong kho, dùng bình nhanh, giới hạn sở hữu và thưởng nhật ký một lần. `:core:r521Regression` chạy thêm ca RPG trong `R521CombatSmoke`. |
| Bản lưu v4 | **PASS** giữ xu, túi, trang bị, kho, độ bền, dữ liệu rèn và hồi chiêu vật phẩm. Bản v1–v3 nhận túi khởi đầu theo lớp/họ đã lưu và bù vật phẩm nhật ký nếu cờ thu đã bật. Kiểm sai phiên bản và giới hạn túi. |
| Build Desktop và Web | **PASS** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`. [Log](../build/qa/r532-final/m4-rpg/build.log). |
| Desktop, render và thao tác | **PASS** Tab, trang bị lại búa, mua bình, cất bình, F mở lò rèn và ghi save. Replay lưu riêng kiểm Continue từ v1, luồng tử trận/hồi sinh và giữ tệp lỗi. [Cách chạy](../tools/qa/README.md#rpg-trại-tro-tàn) · [RPG và ảnh](../build/qa/r532-final/m4-rpg/desktop-rpg-final) · [Continue](../build/qa/r532-final/m4-rpg/desktop-save). |
| Desktop, lượt chơi ở chỉ số gốc | **PASS** Rogue dùng Bow, đi Trại → Hầm → Trại, hạ ba địch ở HP gốc và nhận 54 EXP. Nghỉ hồi 77 → 95 HP. [Replay đại diện](../build/qa/r532-final/m4-rpg/rogue-bow). |
| Chrome WebGL | **PASS** Tab mở túi, tháo và trang bị lại búa bằng Enter, lưu v4, tải lại ở Hầm và về Trại nghỉ. Khởi chạy qua HTTP, gửi phím qua CDP. [Log và ảnh](../build/qa/r532-final/m4-rpg/web-final). |

Đối chiếu hình ảnh túi đồ phát hiện atlas thiếu bốn glyph Ĩ/ĩ/Ũ/ũ. Đã thêm vào hai atlas hiện hành, giữ hai mặt chữ, mật độ và cỡ HUD. Bảng túi/cửa hàng/kho hiện nhãn của nhóm đang chọn. Thử lò rèn qua bảng Desktop và giao dịch rèn qua mô phỏng. Thi triển Rune, thưởng các chương và chuyển bản lưu chiến dịch thuộc M5.

M4 còn mở cho socket projectile mặt đất, tích lực và nghiệm thu hình ảnh/âm thanh, kỹ năng, địch cùng các ca hiệu năng còn thiếu. M5–M7 tiếp tục chờ cổng M4. Sáu chỉnh sửa có sẵn và hai file chỉ thị nằm ngoài commit này.

## R5.3.2 · Điểm bàn giao sang phiên tiếp theo

Tiếp tục theo `IRONBOUND_R532_CODEX_MASTER_CLEANUP.md` ở gốc workspace. Mốc kỹ thuật `bb52b3fe9214902ad37d604a7f92668ce539bcb6` đã push và xác minh trên `r521/architecture-refactor`. Các sửa đổi riêng trong `docs/CLEANUP_R53.md`, `docs/PROGRESS_R521.md`, `tools/R4Smoke.java`, `tools/import_r4.py`, `tools/qa/ReviewCharge.java` và `tools/qa/run_r531.py` vẫn nằm ngoài commit. Hai file chỉ thị vẫn ở workspace.

| Mốc | Trạng thái khi dừng |
| --- | --- |
| M0 | **PASS** xác minh nhánh, điểm kế thừa, diff và kiểm kê gồm tệp ignored. Sáu lock Gradle giữ nguyên. |
| M1 | **Đã dọn phần xác minh được.** Dung lượng xóa 2.068.082.029 byte. Sáu gói lịch sử chuyển sang kho ngoài dự án, tổng 1.219.430.451 byte. Còn replay nguồn và art thô cần đối chiếu trước khi dọn tiếp. |
| M2 | **PASS trong hai cảnh.** Dùng chung phiên qua cổng, Continue và trạng thái phòng. App-image dùng JAR của `installDist`. New Game và Continue mặc định của chiến dịch vẫn qua `ExplorationView`. |
| M3 | **Đã nghiệm thu trong phạm vi đã ghi.** Dash B, điều khiển chính, typography, idle và lighting độc lập VFX. Còn socket mặt đất và tích lực, khớp frame với đòn, đối chiếu âm thanh và hiệu năng dưới tải. |
| M4 | **Đang mở.** Giữ kết quả 12/12 tuyến hai phòng ở chỉ số gốc, 12/12 combo trên mục tiêu di động, 24/24 phòng thủ và replay socket trên không. Còn túi đồ, trang bị, Forge, thương nhân, kho, phần thưởng và các ca hình ảnh/đòn nêu ở M3. |
| M5 | **Chờ M4.** Chưa mở thêm 17 cảnh hoặc nhập `IRONBOUND_CHAPTERS_LOADING.zip`. |
| M6 | **Chờ chuyển chiến dịch.** Runtime theo nhóm chức năng, gỡ luồng 2.5D và React/Vite, chuyển nguồn có giá trị sang kho sau khi xử lý các phần còn phụ thuộc. |
| M7 | **Chưa phát hành.** Bản Windows hiện hành đã qua smoke khởi chạy. Còn build clone sạch, thử input trên EXE, toàn chiến dịch 19 cảnh và ba kết thúc. |

Bước tiếp theo tại M4 là nối Inventory, Forge, thương nhân và kho của hai cảnh qua model `CampaignPanels`, dùng lại `GearLedger` và `ForgeService`. Nối thưởng nhật ký theo `campaign.interactions.collect_journal`. Kiểm trang bị, số dư, giới hạn túi, giao dịch lỗi và Continue từ các save platformer v1–v3 trước khi xác nhận mốc RPG. Phần này đã rà caller và dữ liệu, chưa sửa gameplay. Dừng tại đây theo yêu cầu của chủ dự án.

## R5.3.2 · MASTER CLEANUP, kiểm kê và thống nhất đóng gói Desktop

Kế thừa `7d22c2f`, đã đối chiếu `HEAD` với SHA trên GitHub và kiểm diff chưa stage. Sáu chỉnh sửa có sẵn của chủ dự án và hai file chỉ thị giữ ngoài commit. Cổng M4 tiếp tục từ kết quả 12/12 lượt chơi chỉ số gốc và 24/24 lượt phòng thủ. Ưu tiên Inventory, trang bị, Forge, giao dịch và thưởng, sau đó các socket mặt đất, tích lực và VFX còn thiếu.

| Phạm vi | Kết quả |
| --- | --- |
| Kiểm kê toàn workspace | **PASS** đo tệp tracked, untracked, ignored và `.git` riêng. Báo cáo có 30 tệp và 30 thư mục lớn nhất, ZIP, EXE, mã QA chỉ có trong `build` và 1.370 nhóm khớp SHA-256 trước dọn. Sáu lock của Gradle đo được kích thước và bỏ qua khi đọc hash. Không gặp junction hoặc symlink. |
| Dọn phần tái tạo được | **PASS** xóa 2.068.082.029 byte gồm ba app-image đã có bản thay thế, staging Desktop và hai JAR cũ. Giữ một app-image Windows tại đường dẫn shortcut hiện tại. Giữ log và ảnh của các lượt nghiệm thu. |
| Chuyển kho | **PASS** sáu gói, 1.219.430.451 byte. Đọc ZIP và gzip/tar, đối chiếu dung lượng và SHA-256 với bản ở `D:/project/IRONBOUND_ARCHIVE` trước khi bỏ bản trùng trong workspace. Kho cùng ổ đĩa. |
| Dung lượng đo lại | Workspace 10.507.337.479 → 7.641.881.846 byte, trong đó Git ignored 9.574.356.664 → 6.708.899.385 byte. `.git` giữ 460.142.335 byte tại hai lần đo. |
| Build và payload | **PASS** `:core:r521Regression :lwjgl3:installDist :html:standalone`. Hai task staging cũ gọi chung `installDist`. Verifier so 323 tệp runtime trong JAR Desktop, app-image và Web standalone. |
| Chạy Windows | **PASS** `tools/package_r5_windows.ps1` dựng staging, chạy EXE với JVM kèm theo và thay bản hiện hành sau khi xác nhận vòng render LWJGL3. Lần đầu bộ kiểm phát hiện chính tiến trình QA cùng tên, đã giới hạn kiểm theo đường dẫn bản hiện hành và chạy lại thành công. Ca này kiểm khởi chạy, không kiểm input trong EXE. |

**KEEP** save, database, cấu hình cá nhân và cache Gradle offline. **GENERATED** đầu ra Gradle còn dùng trong M4. **MIGRATE** runtime theo phiên bản, luồng R5 và shell React còn caller, chờ M5/M6. **ARCHIVE** QA lịch sử còn replay nguồn. **REMOVE** JAR, staging và app-image trùng đã kiểm. **NEEDS_REVIEW** cây art nguồn và mã QA độc nhất cần đối chiếu caller, giấy phép hoặc bản lưu trước khi dọn. `build/handoff/r531-review-work/raw` vẫn là đầu vào của công cụ QA lịch sử. Chưa nhập ZIP chuyển chương và chưa mở thêm cảnh.

[Kiểm kê và sổ dọn cục bộ](../build/qa/r532-final/master-cleanup) · [Log EXE thay thế](../build/qa/windows-package/exe-smoke.log).

## R5.3.2 · Yêu cầu bổ sung cho M5

**Chờ cổng M4.** Gói `IRONBOUND_CHAPTERS_LOADING.zip` do chủ dự án cung cấp sẽ được dùng khi chuyển chiến dịch 19 cảnh. Phần giới thiệu chương dùng tranh bàn giao. Loading phản ánh tài nguyên tải thực tế và kết thúc ngay khi vào cảnh được. Chuyển phòng thường dùng fade nhẹ. Giới thiệu vật phẩm đối chiếu nguồn truyện và dữ liệu canonical, dùng Cormorant Garamond và Noto Sans chung. Intro, logo và concept giữ theo bản đã duyệt. Chỉ nhập payload runtime cần thiết. Dọn bản ZIP và preview nằm trong dự án sau khi xác minh tích hợp, kiểm bản gốc và theo [quy trình tài nguyên](ASSETS_GUIDE.md#nhập-gói-bàn-giao).

## R5.3.2 · M4, ma trận chơi hai phòng ở chỉ số khởi đầu

Replay Desktop `ReviewOpeningPlay` đi từ Trại đến Hầm qua cổng tương tác, nhặt nhật ký, dọn ba tầng, rồi đi cổng về nghỉ tại Trại. Mỗi lượt giữ HP địch gốc, hạ đủ ba chuột bằng đòn đánh và nhận đúng 54 XP. Bow/Magic dùng menu Developer để chọn họ vũ khí trước khi bắt đầu; đường đổi trang bị qua túi đồ còn chờ tích hợp. Các ô ghi HP trước và sau nghỉ tại Trại.

| Lớp | Native | Bow | Magic |
| --- | --- | --- | --- |
| Smith | PASS 83 → 110 | PASS 92 → 110 | PASS 92 → 110 |
| Runebound | PASS 95 → 122 | PASS 104 → 122 | PASS 104 → 122 |
| Rogue | PASS 86 → 95 | PASS 77 → 95 | PASS 77 → 95 |
| Gadgeteer | PASS 84 → 102 | PASS 84 → 102 | PASS 84 → 102 |

[Lệnh tái hiện](../tools/qa/README.md#trại-hầm-trại-ở-chỉ-số-khởi-đầu) · [Native](../build/qa/r532-final/campfire-route) · [Bow/Magic](../build/qa/r532-final/shared-route).

## R5.3.2 · M4, nghỉ tại Trại và pose kỹ năng

- **PASS RPG lửa trại.** F trong vùng `rest` tại Trại hồi HP, thể lực và Ember theo luật chiến dịch. Đạn, hồi chiêu và sổ thưởng được giữ. Replay bốn lớp Native đi Trại → Hầm → Trại → lửa trại bằng input, dùng HP và XP thực tế. Smith hồi 83 → 110, Runebound 95 → 122, Rogue 86 → 95 và Gadgeteer 84 → 102, mỗi lớp giữ 54 XP. [Replay Desktop](../build/qa/r532-final/campfire-route).
- **PASS build và WebGL.** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone` và `python -X utf8 tools/qa/run_web_smoke.py --save --output build/qa/r532-final/web-campfire`. Lượt browser bố trí HP 82 trong profile QA, Continue ở Hầm, về Trại nghỉ và xác nhận save ghi 110 HP. [Build](../build/qa/r532-final/m4-campfire-build.log) · [WebGL](../build/qa/r532-final/web-campfire/result.log).
- **PASS binding và nhịp thi triển Desktop, 4 tổ hợp bổ sung.** `capture --mode=--r53-review --trace-only` cho Runebound và Gadgeteer với Bow/Magic xác nhận `class.warrior.guardian` và `class.gadget.mine` phát tại frame 2, `class.gadget.mist` tại frame 3. Log nằm tại `build/qa/r531/r532-shared-skill-*`. Kiểm hình ảnh VFX các kỹ năng này trên Web còn **NOT RUN**.

Inventory, Forge và các giao dịch RPG khác cùng socket đạn mặt đất/tích lực vẫn trong phạm vi M4. Chưa bật 17 cảnh còn lại.

## R5.3.2 · M4, phòng thủ và pose parry

- **PASS replay Desktop 24/24** cho 12 tổ hợp ở hai hướng. Giữ đỡ trước báo chiêu gây mất ít HP. Bấm sát nhịp parry giữ HP và mở phản đòn. Phản đòn giảm HP chuột và giữ đạn. Địch tiếp tục đánh tới khi người chơi gục. F hồi sinh tại Trại và giữ đạn. Ca thử bố trí cự ly ban đầu 20 px, giữ HP và sát thương gốc. [Lệnh](../tools/qa/README.md#đỡ-parry-phản-đòn-và-hồi-sinh) · [Hướng phải](../build/qa/r532-final/defense) · [Hướng trái](../build/qa/r532-final/defense-left).
- **PASS pose parry tách khỏi giữ đỡ.** Sự kiện parry chọn pose riêng cùng tick ở hướng đỡ đã khóa. Mỗi họ Bow/Magic được kiểm qua hai frame parry. Phản đòn vẫn chọn pose riêng khi được kích hoạt. [Frame đại diện](../build/qa/r532-final/defense-left/0-1/parry.png) · [Frame hồi](../build/qa/r532-final/defense-left/0-1/parry-recovery.png).
- **PASS build và WebGL.** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`. Bài Chrome `--gates` xác nhận render và thao tác chuyển phòng. Parry theo frame trên WebGL còn **NOT RUN**. [Build](../build/qa/r532-final/m4-defense-build.log) · [WebGL](../build/qa/r532-final/web-defense-build/result.log).

M4 còn mở cho RPG trong hai phòng, điểm phát đạn mặt đất/tích lực và phần kiểm animation/VFX còn thiếu. Kiểm tra phòng thủ dùng bố trí cự ly có kiểm soát, tách riêng với lượt chơi tuyến Trại–Hầm ở chỉ số khởi đầu.

## R5.3.2 · M4, hướng dẫn phân tầng và bản lưu v3

- **PASS mô phỏng tám bài hướng dẫn.** `:core:r521CombatSmoke` kiểm đi đủ quãng đường, nhảy, lướt, đòn thường tới khung tác động, nhả tích lực, đỡ, leo thang và rơi qua bục một chiều. Các bài ghi tiến độ từ kết quả mô phỏng. Tiến độ độc lập với nhiệm vụ, EXP và điều kiện mở cổng. Gợi ý hiển thị theo phím đang gán, vị trí và ngữ cảnh. [Log](../build/qa/r532-final/m4-tutorial-sim.log).
- **PASS Desktop.** `python -X utf8 tools/qa/run_r531.py save532 r532-tutorial-desktop` kiểm đọc v2, Continue từ v1, lưu v3 và giữ trạng thái bỏ qua hướng dẫn khi hồi sinh. Replay `ReviewOpeningPlay` qua đủ bốn lớp Native ở chỉ số khởi đầu, mỗi lớp đạt bài di chuyển, đòn thường và leo thang với 54 XP qua ba nguồn thưởng. [Lưu và hồi sinh](../build/qa/r531/r532-tutorial-desktop/input.log) · [Bốn lớp](../build/qa/r532-final/tutorial-route).
- **PASS build và WebGL.** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone` và `python -X utf8 tools/qa/run_web_smoke.py --save --output build/qa/r532-final/web-tutorial`. Chrome xác nhận hai bài đi bộ và nhảy được giữ sau tải lại, Continue và quay về Trại. [Build](../build/qa/r532-final/m4-tutorial-build.log) · [WebGL](../build/qa/r532-final/web-tutorial/result.log).

M4 còn mở cho Inventory/Forge và các giao dịch RPG trong hai phòng, các socket đạn trên mặt đất và tích lực, cùng phần nghiệm thu animation/VFX còn thiếu. Chức năng xem lại trong Pause khởi tạo lại tiến độ hướng dẫn. Save v1/v2 dùng tiến độ hướng dẫn ban đầu khi thiếu trường.

## R5.3.2 · Typography, HUD và replay hai phòng

- **PASS font tiếng Việt.** Hai atlas mật độ 2× dùng chung qua `UiFonts`. Cormorant Garamond dùng cho tiêu đề, tên boss, tên địa danh và thoại. Noto Sans dùng cho chỉ số, điều khiển và số sát thương. Kích thước chữ HUD tăng mặc định 20%. Nhãn dài tự vừa khung. Số sát thương lấy từ HP thực mất và đi theo công tắc VFX. [Nguồn và lệnh tạo font](ASSETS_GUIDE.md#font-giao-diện).
- **PASS Desktop** ở 960×540, 1280×720 và 1920×1080. `R5UiSmoke <width> <output> 0 --campaign` lưu ảnh menu, Settings, tutorial, Inventory, Forge, Journal và cutscene. Lượt chiến dịch này là smoke test có fixture HP/XP. [Ảnh và log](../build/qa/r532-final/typography).
- **PASS bốn lớp Native ở chỉ số khởi đầu.** [ReviewOpeningPlay](../tools/qa/ReviewOpeningPlay.java) dùng input Desktop để gặp thợ trưởng, đi qua cổng thật, nhặt nhật ký, leo hai thang, hạ ba chuột ở HP gốc rồi về Trại. Mỗi lớp được 54 XP từ ba ID thưởng. Rogue nạp đạn giữa các trận để tránh bị ngắt lúc đang chịu đòn. [Log và ảnh](../build/qa/r532-final/typography).
- **PASS build, payload và chạy thực tế.** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :lwjgl3:playerJar :lwjgl3:previewJar :html:standalone`. Verifier khớp 323 tệp runtime trong hai JAR và Web. [WebGL và Continue](../build/qa/r532-final/typography/web/result.log) · [EXE thử nghiệm](../build/qa/r532-final/typography/windows/IRONBOUND-R53/IRONBOUND-R53.exe) · [Log EXE](../build/qa/r532-final/typography/windows-smoke/exe-smoke.log).

M4 còn mở cho RPG, tutorial đầy đủ và rà socket/animation/VFX còn thiếu. Trại và Hầm là hai cảnh platformer đã chạy. M5–M7, 17 cảnh còn lại và bản phát hành chính thức vẫn đang chờ.

## R5.3.2 · M4, điểm nhả Bow trên không

- **PASS bốn socket Bow** tại frame 18 của `air_attack`. Tọa độ lấy ở gờ đặt tên của cung trên frame đã nhả. Cả vật thể va chạm và hiệu ứng nhả dùng chung tọa độ theo pivot của frame đang vẽ. [Ảnh đo từ atlas](../build/qa/r532-final/sockets/air-bow-18.png).
- **PASS Desktop 8/8.** `python -X utf8 tools/qa/run_r531.py capture r532-air-bow-<lớp> --hero <0..3> --weapon 1 --mode=--air-bow --trace-only` xác nhận mỗi lớp bắn khi đang lên hướng phải và đang rơi hướng trái. Cả tám phát từ frame 18 tại socket đã lật. [Clip và ảnh đại diện Gadgeteer](../build/qa/r531/r532-air-bow-visual).
- **PASS build, hồi quy và WebGL.** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone` kiểm 20 socket Bow/Magic trên không, rồi `python -X utf8 tools/qa/run_web_smoke.py --air-bow --output build/qa/r532-final/web-air-bow-verified` lấy frame Smith nhả tên và VFX trên Chrome. [Build](../build/qa/r532-final/m4-air-bow-build.log) · [Frame WebGL](../build/qa/r532-final/web-air-bow-verified/bow-air.png).

Phạm vi socket đợt này là phát Bow khi đang ở trên không. Còn điểm phát trên mặt đất, đòn tích lực và Native projectile trong danh sách chờ của M4. Hai phòng thử vẫn là phạm vi gameplay của checkpoint.

## R5.3.2 · M4, combo trên địch di động và nhật ký platformer

- **PASS combo trúng 12/12 tổ hợp trên địch di động**, tính 10 ca trước và hai ca Native bổ sung. Smith và Gadgeteer nhảy qua `warden.pulse` rồi bấm/nhả ba lần trong cửa sổ phản công của Archive Warden 180 HP. Smith ghi ba lần giảm HP ở tick 87, 148 và 209. Gadgeteer ghép ID phát 1–3 với hit ở tick 136, 209 và 282. Hai ca cùng có `poses=7 committed=7 damage=7`. Lượt đánh trực diện trước đó vẫn là bằng chứng quái có thể ngắt chuỗi. [Smith](../build/qa/r531/r532-warden-recovery-0/input.log) · [Gadgeteer](../build/qa/r531/r532-warden-recovery-3/input.log).
- **PASS Nhật ký và Bản đồ trong hai phòng.** J/M dùng binding đang gán và mở UI chiến dịch dùng chung. Trạng thái nhiệm vụ, vị trí, nhật ký đã nhặt và điểm hồi sinh đọc từ phiên platformer. Mục tiêu dọn Hầm đọc nhóm địch canonical. Mở bảng làm dừng mô phỏng và quay lại đúng phòng. [Desktop](../build/qa/r531/r532-journal-desktop-verified) · [WebGL](../build/qa/r532-final/web-journal-verified).
- **PASS build và hồi quy** với `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`. Ca mục tiêu Nhật ký chạy lại bằng `:core:r521CombatSmoke`. `R5UiSmoke 960 build/qa/r532-final/legacy-journal-after-platformer 0 --chapter` kiểm luồng Chương I cũ với HP địch có kiểm soát. [Build](../build/qa/r532-final/m4-journal-build.log) · [Hồi quy trạng thái](../build/qa/r532-final/m4-journal-goals.log) · [Chương I](../build/qa/r532-final/legacy-journal-after-platformer/result.log).

Cổng M4 tiếp tục mở cho tutorial/RPG trong hai phòng, xác nhận animation và VFX của các họ vũ khí, cùng kiểm các đường đạn và socket còn lại. Hai ca combo bổ sung dùng chuột và phím thật qua lớp input Desktop trong phòng thử, ở chỉ số cơ bản của nhân vật.

## R5.3.2 · M4, đòn phụ và hai nhịp Guardian

- **PASS mô phỏng 9/9 loại địch, 3 lượt.** [ReviewEnemyAttacks](../tools/qa/README.md#đòn-chính-đòn-phụ-và-phase-boss) đứng trong tầm để quan sát đủ đòn theo từng phase rồi mới tấn công. Smith cầm Cung dùng cấp thử 7/10/14/18. Tất cả địch bắt đầu ở HP manifest và bị hạ bằng sát thương. Guardian từ 1.050 HP đi qua ba phase, phát đủ `final.slam`, `final.sweep`, `final.beam`, `final.wave` và hai nhịp `final.double`. [Trace tổng hợp lượt 1](../build/qa/r532-final/enemy-attacks/verified-1.log).
- **PASS hồi quy vùng chạm và thời gian.** `R521CombatSmoke` kiểm đòn lặp tại hai vị trí, nhịp đầu hụt và nhịp hai trúng. Hai nhịp cách đúng 66 tick ở 120 Hz. Lần đầu test phát hiện sai số float đẩy nhịp hai sang tick 67. [Log lần đầu](../build/qa/r532-final/m4-repeat-impact-combat.log) · [Build sau sửa](../build/qa/r532-final/m4-repeat-impact-build.log).
- **PASS render Desktop với fixture VFX.** Nhịp đầu hiện nova tại x=480 cùng lúc vùng báo nhịp hai mở tại x=665. Nhịp hai hiện nova tại x=665. Bài thử giữ nguyên 1.050 HP boss và đặt sẵn đòn để đối chiếu hai frame. [Bằng chứng Desktop](../build/qa/r532-final/enemy-attacks/desktop-impact.log) · [Nhịp một](../build/qa/r532-final/enemy-attacks/strike-1.png) · [Nhịp hai](../build/qa/r532-final/enemy-attacks/strike-2.png).
- **PASS build và smoke WebGL.** `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone` và `python -X utf8 tools/qa/run_web_smoke.py --gates --output build/qa/r532-final/web-repeat-impact-smoke`. Web kiểm render và qua cổng hai chiều. [Log WebGL](../build/qa/r532-final/web-repeat-impact-smoke/result.log).

Cổng M4 còn mở. Nghiệm thu hình ảnh đòn phụ trên Web, animation/VFX của các họ vũ khí, combo Native trên địch di động và tutorial/RPG đầy đủ trong hai phòng vẫn còn thiếu. Replay boss dùng phòng cô lập và cấp tham chiếu, nên chưa tính là lượt chơi chiến dịch.

## R5.3.2 · M4, tích lực và mở Hầm theo nhiệm vụ

- **PASS nhả 12/12 và xác nhận hit 12/12 với mục tiêu trong tầm.** `python -X utf8 tools/qa/run_r531.py charge r532-charge-<lớp>-<họ> --hero <0..3> --weapon <0..2> --trace-only` ghi lúc bắt đầu tích lực, nhả và trúng vào `build/qa/r531/r532-charge-*/input.log`. Fixture gốc trúng 11/12. Runebound Native hụt ở khoảng cách 41,85 px lúc chạm, trong khi manifest quy định tầm 40 px. Đo riêng ở 30 px xác nhận đòn trúng, HP chuột 36 → 11. [Mã QA tạm và hai log](../build/qa/r532-final/charge-range). Hai công cụ tích lực giữ nguyên nội dung chỉnh sửa có sẵn.
- **PASS build và hồi quy** với `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`. [Log](../build/qa/r532-final/m4-opening-build.log).
- **PASS thao tác Desktop.** `python -X utf8 tools/qa/run_r531.py save532 r532-opening-journal-desktop` chạy tới cổng khóa, quay lại gặp thợ trưởng bằng F, qua cổng ba lần và Continue từ bản lưu v1. Ca nhặt nhật ký bố trí trước vị trí người chơi để kiểm tương tác F và giữ cờ qua lưu, Continue và hồi sinh. Ca lưu giữ nguyên save lỗi phiên bản. [Log và ảnh](../build/qa/r531/r532-opening-journal-desktop).
- **PASS render và thao tác WebGL.** `python -X utf8 tools/qa/run_web_smoke.py --save --output build/qa/r532-final/web-opening-save-verified` kiểm gặp thợ trưởng, vào Hầm, lưu v2, tải lại trang, Continue và trở lại Trại. Bài thử chờ HUD sau tải atlas bất đồng bộ. [Log và ảnh](../build/qa/r532-final/web-opening-save-verified).

Hai phòng thử dùng cờ canonical `quest_ember_started` để mở cổng theo layout. Save v2 giữ cờ nhiệm vụ và nhật ký. Save v1 suy ra quyền vào Hầm từ cảnh, cổng đến hoặc bản ghi địch đã lưu. HUD hướng dẫn theo vị trí thợ trưởng, cổng, thang và mặt bục một chiều. **M4 còn mở** với tutorial/RPG đầy đủ, nghiệm thu animation/VFX và các socket còn thiếu, combo Native dưới áp lực địch, đòn phụ và đủ phase boss. Phạm vi runtime của checkpoint vẫn là Trại và Hầm.

## R5.3.2 · Checkpoint socket Magic trên không

- **PASS** đo và ghép 16 socket `release` ở frame 16–19 cho cả bốn lớp. Tọa độ lấy ở mép sáng của đầu trượng trên atlas, tính từ góc frame. Cùng pivot, scale và hướng lật của sprite áp dụng cho đạn và VFX cộng sáng. [Ảnh đo](../build/qa/r532-final/sockets/air-staff-tips.png).
- **PASS** tám lượt Desktop, gồm nhảy lên hướng phải và rơi xuống hướng trái cho mỗi lớp. Cả tám nhả ở frame 18. [Replay 1× và 0,25×](../build/qa/r532-final/air-magic-replays) · [Xác minh đủ 114 frame mỗi video](../build/qa/r532-final/air-magic-replays/verification.tsv). [Ảnh WebGL](../build/qa/r532-final/web-air-magic/magic-air.png).
- **PASS** `:core:r521Regression :lwjgl3:installDist :lwjgl3:playerJar :lwjgl3:previewJar :html:standalone`. Ca mô phỏng xác nhận chạm một lần khi địch áp sát đầu trượng, địch cao và mục tiêu di chuyển. Quỹ đạo ngang đi qua phía trên địch thấp, hụt mục tiêu ở phía sau đầu trượng và dừng ở tường. [Log](../build/qa/r532-final/air-socket-build.log).
- **PASS** 319 tệp runtime trên `playerJar`, `previewJar` và Web. Cả ba dùng danh mục [runtime-assets.json](../gradle/runtime-assets.json). Clone sạch và đóng gói lại EXE sau thay đổi socket còn **NOT RUN**.
- **PASS** một lượt mô phỏng Guardian với HP gốc 1.050, Smith cầm Cung theo preset cấp 18. Hai chuyển phase ở 667 và 335 HP. Guardian về 0 HP bằng sát thương đòn đánh. Ca này đo phase, quan sát hai ID đòn và dùng preset thử riêng, chưa phải lượt chiến dịch. [Lệnh tái hiện trong mã QA](../build/qa/r532-final/guardian/GuardianReplay.java) · [Log](../build/qa/r532-final/guardian/result.log).
- **PASS đo hiệu năng, mục tiêu khung hình ổn định chưa đạt.** Đã chạy OFF/LITE/LIT ở 960×540, 1280×720 và 1920×1080 trên RTX 4060 Laptop, giới hạn 60 FPS. Đây là số đo trước bản vá socket. [81 dòng đo theo tải](../build/qa/r532-final/render-bench-summary.log).

Cổng M4 còn mở. Ca Smith và Gadgeteer Native vẫn bị ngắt combo trên địch di động. Còn đối chiếu socket các họ đạn khác, đánh phụ/phase boss còn lại và nghiệm thu tutorial, RPG trong platformer. Chưa chuyển thêm 17 cảnh. Thay đổi công cụ `ReviewCharge.java` và `run_r531.py` đang chờ chạy ma trận tích lực.

## R5.3.2 · M3/M4, kiểm thử phòng thử và cổng chuyển cảnh

- **PASS build và hồi quy.** `:core:r521Regression :lwjgl3:installDist :html:standalone` qua sau khi nối xử lý mất focus và trace đạn. Desktop `controls532` xác nhận giữ chuột rồi mất focus không phát đòn khi nhả, và lần bấm mới vẫn hoạt động. WebGL qua kiểm thử tải material với VFX tắt. [Build](../build/qa/r532-final/m3-focus-trace-build.log) · [Điều khiển Desktop](../build/qa/r531/m3-focus-desktop-verified/input.log) · [WebGL](../build/qa/r532-final/web-focus-trace/result.log).
- **PASS mô phỏng 8 kỹ năng.** Kiểm cấp mở, parry trước Riposte, chi phí, hồi chiêu, Thế Hộ Vệ và vùng làm mát. Năm kỹ năng gây trực tiếp được thử với hai mục tiêu 74 HP, hụt ngoài tầm và bị tường chắn. Forge Slam và mìn trúng cả hai. Breaker, Pierce và Slide chỉ trúng mục tiêu đầu. [Hồi quy](../build/qa/r532-final/m4-air-magic.log).
- **PASS phát Magic trên không ở bốn lớp.** Mô phỏng qua cả hai hướng. Replay Desktop nhận đúng `air_attack`, frame 18. **FAIL ở vị trí nhả**. Điểm đạn đang lấy từ chân và các clip trên không thiếu socket phát đạn. [Kiểm kê socket và ảnh](MISSING_ANIMATION_VFX.md#điểm-nhả-đạn-trong-r532).
- **PASS đòn mở của 9/9 địch ở HP chuẩn.** `capture --mode=--enemies --trace-only` quan sát đủ báo chiêu và đòn đầu, gồm Guardian 1.050 HP. Đòn phụ, đủ phase và giao chiến boss đến khi thắng ở chỉ số chuẩn còn **NOT RUN**. [Replay đòn mở](../build/qa/r531/m4-enemy-openings-verified/input.log).
- **PASS tương thích chiến dịch R5.1 với fixture.** `R5UiSmoke 960 build/qa/r532-final/legacy-campaign-verified 0 --campaign` qua năm chương, nhiệm vụ phụ, kho, lò rèn, điện ảnh, ba kết thúc, điều kiện thiếu lore, credits và save lỗi. Ca này dùng HP và XP có kiểm soát. [Log](../build/qa/r532-final/legacy-campaign-verified/result.log).
- **PASS app-image thử nghiệm.** Script `tools/package_r5_windows.ps1` tạo [EXE thử nghiệm](../build/qa/r532-final/windows-checkpoint/IRONBOUND-R53/IRONBOUND-R53.exe) từ workspace. `tools/qa/check_windows_exe.py` xác nhận vòng render chạy bằng JVM đi kèm. Verifier thấy 318 tệp runtime ở JAR và Web. [Log EXE](../build/qa/r532-final/windows-run/exe-smoke.log).

### Nhịp combo ghi nhận trên mục tiêu di động

Hồi quy với bia đứng qua 36 lần trúng ở cả 12 tổ hợp. Bảng dưới là replay chuột thật trong Hầm, địch bắt đầu ở HP chuẩn. Cung mở lượt ở khoảng 135 px, trong tầm 150 px của cấu hình. Trượng mở lượt ở 160 px khi địch tiến tới. Các ô PASS chỉ xác nhận ba nhịp đã trúng trong lượt thử tương ứng.

| Lớp | Native | Bow | Magic |
| --- | --- | --- | --- |
| Smith | FAIL 1–2. Guard 74 HP bị hạ sau các chuỗi ngắt, Warden 180 HP vẫn ngắt chuỗi. | PASS 1–3 | PASS 1–3 |
| Runebound Warrior | PASS 1–3 | PASS 1–3 | PASS 1–3 |
| Rogue Gunner | PASS 1–3, 6 ID đạn; chi phí 2 đạn mỗi lượt bóp cò. | PASS 1–3 | PASS 1–3 |
| Gadgeteer | FAIL 1–2 trên Guard và Warden. | PASS 1–3 | PASS 1–3 |

Log gốc nằm trong `build/qa/r531/m4-clockwork-*`, `m4-bow-range-*` và hai ca `m4-*-warden-interrupt`. Smith mất HP ở tick 41, 228 và 409. Gadgeteer mất HP ở tick 65 và 261. Trace `PROJECTILE_RELEASE` và `PROJECTILE_HIT` ghép theo ID viên, có nguồn, tọa độ, hướng, mục tiêu và HP trước/sau.

**Cổng M4 chưa đạt.** 10/12 tổ hợp có replay xác nhận đủ ba nhịp trúng trên mục tiêu di động. Còn các tổ hợp Native bị ngắt, vị trí nhả đạn, đối chiếu đòn phụ/phase boss, tutorial phân tầng và lượt chơi chỉ số chuẩn. Giữ phạm vi hai cảnh platformer. Gói thử này dùng để kiểm gameplay và render tại checkpoint.

## R5.3.2 · M3, va chạm đạn và ánh sáng

- **PASS mô phỏng và build hai nền tảng** với `:core:r521Regression :lwjgl3:installDist :html:standalone`. Ca đỏ `pre-projectile/result.log` tái hiện mục tiêu đứng trước tường bị bỏ qua khi cả hai nằm trên đoạn đạn đi trong cùng tick. Hồi quy mới kiểm chạm gần nhất, tường mỏng, bục một chiều, 36 lần chạm theo 12 tổ hợp và một lượt bắn Rogue Native phát hai ID đạn, tiêu đúng chi phí gốc 8 → 6. [Log build](../build/qa/r532-final/m3-combat-lighting-build.log).
- **PASS render WebGL** với `python -X utf8 tools/qa/run_web_smoke.py --output build/qa/r532-final/web-vfx-independent-after`. LITE tải sprite và LIT tải material khi VFX đang tắt. Lượt nền thiếu request material cùng ca kiểm thử. [Log WebGL](../build/qa/r532-final/web-vfx-independent-after/result.log).
- **NOT RUN** phần nghiệm thu theo từng viên đạn và socket nhả. Hình học giữ va chạm trên đoạn đường đi, và mặt trên của bục một chiều chặn đạn đi xuống. Còn đối chiếu thân địch, grip/muzzle, lượt trúng trên không và nhịp combo của địch ở HP chuẩn. Ma trận M4 vẫn mở.

## R5.3.2 · M2, lưu hai phòng thử

| Hạng mục | Kết quả | Bằng chứng và cách chạy |
| --- | --- | --- |
| Build và hồi quy | PASS | `:core:r521Regression :lwjgl3:installDist :html:standalone` với Gradle home trong workspace. [Log](../build/qa/r532-final/m2-save-build-verified.log). Lần đầu lỗi biên dịch GWT vì gọi `clone()` trên mảng. Đã thay bằng `Arrays.copyOf` và build lại. |
| Desktop Save/Continue | PASS | `python -X utf8 tools/qa/run_r531.py save532 m2-platformer-save-verified`. Dùng tệp riêng trong mỗi lượt QA. Khởi tạo lại game từ tệp, khôi phục Hầm và địch, tiếp tục trạng thái gục, hồi sinh ở Trại và từ chối phiên bản lỗi. HP/EXP của bài thử được đặt trước để kiểm lưu trữ. |
| Web Save/Continue | PASS | `python -X utf8 tools/qa/run_web_smoke.py --save --output build/qa/r532-final/web-platformer-save`. Từ menu chọn lớp, đi từ Trại vào Hầm, lưu trong Pause, tải lại trang, Continue về Hầm và qua cổng về Trại để lưu lại. [Log](../build/qa/r532-final/web-platformer-save/result.log). |
| Chuyển save cũ và luồng người chơi | NOT RUN | Slot platformer dùng schema riêng. Save chiến dịch v1 vẫn được đọc bởi luồng chiến dịch hiện có. Còn đưa tutorial, tương tác nhiệm vụ và nghiệp vụ RPG vào hai phòng theo cùng phiên trước khi đổi mặc định. |

Save phòng thử dùng điểm đến có ID trong layout, giữ lớp, họ vũ khí, HP, thể lực, Ember, đạn, các hồi chiêu, EXP, vị trí ngang và HP của địch, cùng sổ thưởng. Hồi sinh giữ đạn, địch và sổ thưởng. Định dạng này dành cho hai cảnh đã bật. Windows ghi tệp nguyên tử qua `DesktopSaveStore`. Trình duyệt ghi Preferences riêng. Chỉ lưu khi rời qua Pause hoặc hồi sinh trong phiên có quyền lưu.

## R5.3.2 · M2, cổng và giao diện dùng chung

| Hạng mục | Kết quả | Bằng chứng và cách chạy |
| --- | --- | --- |
| Layout hai cảnh | PASS | `PlatformSceneData` lấy scene, vùng cổng và điểm đến từ `r521/layouts.json`. Bục kim loại ở Trại nằm trong layout và được giữ khi nhập lại. Phiên thử chỉ mở hai cảnh đã khai báo. |
| Đi qua cổng trên Desktop | PASS | `python -X utf8 tools/qa/run_r531.py gates532 m2-gates-desktop-rogue`. A/D và F đưa Rogue qua ba lượt Trại → Hầm → Trại → Hầm. Ảnh chụp ở cảnh đích và fixture xác minh tọa độ, HP, đạn, stamina, Ember, hồi kỹ năng, quái bị thương/đã chết, EXP và sổ thưởng. |
| Đi qua cổng trên Web | PASS | `python -X utf8 tools/qa/run_web_smoke.py --gates --output build/qa/r532-final/web-gates-integrated`. Chrome WebGL mở phòng thử từ Developer Menu, sau đó dùng phím tương tác và di chuyển. So nhãn cảnh trên canvas sau mỗi lần qua cổng. |
| Build và điều khiển | PASS | `:core:r521Regression :lwjgl3:installDist :html:standalone`. `python -X utf8 tools/qa/run_r531.py controls532 m2-controls-integrated` kiểm tap/hold, đỡ, remap và Pause. |
| Hồi quy giao diện chiến dịch hiện tại | PASS | Biên dịch `tools/R5UiSmoke.java` với `frontend/lwjgl3/build/install/lwjgl3/lib/*` và chạy `R5UiSmoke 960 build/qa/r532-final/campaign-ui-updated 0 --chapter`. Kiểm Chương I, kho đồ, lò rèn, bounty và cổng Chương II với HP địch có kiểm soát. |
| Luồng chiến dịch chung | NOT RUN | Inventory, Forge và Journal nhận hợp đồng nghiệp vụ qua `CampaignPanels`. Phòng thử tái sử dụng atlas, shader, cấu hình và audio khi qua cổng. Còn chuyển tutorial, nhiệm vụ/túi đồ, Save/Continue và hồi sinh vào hai cảnh platformer trước khi đổi lối vào người chơi. |

Giữ file prompt và bốn chỉnh sửa có sẵn ngoài các commit. Cổng M4 tiếp tục chờ nghiệm thu. Mọi nhánh chiến dịch sau Hầm vẫn dùng đường chạy được ghi trong [kiến trúc](ARCHITECTURE.md).

## R5.3.2 · M0 và M1

| Hạng mục | Kết quả | Bằng chứng và cách chạy |
| --- | --- | --- |
| Repo và bảo toàn dữ liệu | PASS | Mốc nền `3db9ef6a386a60b35e8499b63dff421d431dd64a` trên `r521/architecture-refactor`, upstream `origin/r521/architecture-refactor`. Giữ bốn chỉnh sửa có sẵn trong hai tài liệu tiến độ cũ và hai công cụ R4. |
| Hồi quy nền và build hai nền tảng | PASS | PowerShell đặt `$env:GRADLE_USER_HOME = "$PWD\.gradle\tool-home"`, chạy `.\gradlew.bat --offline :core:r521Regression :lwjgl3:installDist :html:standalone`. Khi dùng Gradle home mặc định, Wrapper không ghi được tệp khóa ở `C:\.gradle`. |
| Kiểm kê và dọn cache tái tạo | PASS | Kiểm kê `build/qa/r532-final/inventory-before.json` ghi 10.096 tệp, 7.223.043.279 byte, 199 nhóm ứng viên trùng SHA-256, 0 lỗi đọc, 0 đường dẫn chuyển hướng. Đã dọn 10 tệp Python bytecode, 147.760 byte, sau khi kiểm nguồn tương ứng và trạng thái ignored. Sổ xóa nằm trong `deleted-generated.csv` cạnh bản kiểm kê. |
| Di chuyển kho ngoài dự án | NOT RUN | Kho đích chưa tồn tại. Giữ nguồn duy nhất, rollback, gói QA và bằng chứng được tham chiếu. Đợt dọn chính tại mốc nền có sổ kiểm kê riêng. |
| Checkpoint Git | PASS | Xác minh remote, push và so SHA `b3894df0a8422cc6b91b8c6cd0a07ba44b7c58f8` bằng `git ls-remote origin refs/heads/r521/architecture-refactor`. |

Phân loại hiện tại. **KEEP** gồm mã, nguồn gốc, save, công cụ QA và bản chạy gần nhất. **GENERATED** gồm đầu ra module và cache Gradle cần cho build offline. **MIGRATE** gồm code và asset legacy còn caller, chờ chiến dịch platformer đạt nghiệm thu. **ARCHIVE** gồm ZIP QA và gói rollback. **REMOVE** gồm cache bytecode đã kiểm nguồn. **NEEDS_REVIEW** gồm ZIP nguồn chưa có bản đối chiếu Drive và bằng chứng lịch sử còn được công cụ gọi. Xem [kiểm toán đợt dọn chính](CLEANUP_R532.md).

Tiếp theo là M2, kiểm cổng hai chiều bằng input tương tác và giữ phiên chơi khi chuyển Trại/Hầm. Cổng nghiệm thu bốn lớp vẫn mở.

## Lịch sử nền tảng

Ngày 17/12/2026, bộ R4 đã được giải nén, thống kê và đối chiếu với manifest. Client cùng dùng logic khám phá mới trong `frontend/core`.

| Hạng mục | Trạng thái | Bằng chứng |
| --- | --- | --- |
| Bộ nguồn R4 | Đã nhập và kiểm tra | 170 đường dẫn hợp lệ. Kích thước và SHA-256 khớp ở các mục có khai báo |
| Trại Tro Tàn và lối vào | Đã triển khai một phần | Native Smith, hai bối cảnh, đạo cụ, di chuyển hai trục, né, va chạm, nhận nhiệm vụ mở cổng và đi về |
| Giao diện tiếng Việt | Có trong luồng khám phá | Font bitmap có đủ glyph chuỗi HUD hiện tại |
| Giai đoạn 3, bước đầu | Né của Smith tiêu hao thể lực theo manifest | Thanh thể lực đổi khi né. Desktop kiểm tra tiêu hao một lần, hồi sau 450 ms, tốc độ hồi 20/giây và cửa sổ miễn nhiễm 40–200 ms. Cửa sổ miễn nhiễm đã có trong mô phỏng để hệ thống sát thương sử dụng khi tích hợp |
| Hai loop Trại Tro Tàn | Đã kết nối với cảnh | Smoke test desktop khởi tạo audio. Chất lượng nghe và mix chưa nghiệm thu |
| Desktop | Qua biên dịch Java và smoke test render/chơi LWJGL3 | Dùng JDK 26.0.1 và thư viện đã có trong dự án. Còn cảnh báo JNI/deprecation từ phiên bản thư viện |
| Web và phân phối Gradle | Qua build | `:html:standalone` và `:lwjgl3:installDist` hoàn thành với Gradle 9.4.1 và cache trong dự án |
| Chrome | Qua smoke test render/chơi | Bàn phím đưa Smith từ Trại Tro Tàn đến thợ trưởng, qua cổng, quay về và vào lại để đánh chuột. Ảnh chụp xác nhận vùng báo chiêu, hiệu ứng búa và HP giảm khi trúng đòn |
| Combat chiến dịch của Smith | Lát cắt ở lối vào Hầm ngục | Ba chuột theo chân người chơi và khóa hướng lao cắn khi báo chiêu. Smith có đòn thường, tích lực, đỡ, parry, phản đòn và né thực sự chặn sát thương trong cửa sổ miễn nhiễm |
| Menu và phân phối | Tách chiến dịch khỏi Developer Mode | Bản chơi dùng menu Dark Forge. F2 chỉ bật trong lần chạy có `--developer` hoặc shell Web thử nghiệm có cờ rõ ràng. Continue hiển thị chưa khả dụng, Settings có công tắc âm thanh |
| Phòng thử F2 | Qua kiểm tra mô phỏng cả ba đợt | Tạo wave, đòn trúng, vàng/bình, thắng qua cổng, chơi lại và thua khi đứng yên |
| EXP chiến dịch | Bảng cấp 1–20 và thưởng chuột trong phiên | 18 EXP mỗi chuột, tối đa 54 EXP từ ba vị trí hiện có. Rời rồi vào lại không nhận lại EXP. Cấp tăng theo mốc tích lũy |
| Phần còn lại của combat và chiến dịch | Đang triển khai | Hai kỹ năng Smith mở ở cấp 3/7 cần vùng kiếm EXP tiếp theo. Ba lớp khác, họ vũ khí, loot chiến dịch, hành lang, boss và lưu tiến trình chưa tích hợp |

Mục tiêu mở đầu hiện lưu trong phiên chạy. Nhấn Enter từ menu sẽ khởi tạo lại ở Trại Tro Tàn. Xem [kịch bản kiểm thử](TESTING.md) và [lộ trình](ROADMAP.md).
