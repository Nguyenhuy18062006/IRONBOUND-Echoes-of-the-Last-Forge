# Rà soát client và tài nguyên IRONBOUND

Checkpoint R5.3.1 cập nhật phạm vi đóng gói ở [báo cáo dọn dẹp](CLEANUP_R53.md). Các ghi chép dưới đây mô tả lịch sử R4.

## Entry point và nguyên nhân lệch phiên bản

- `frontend/lwjgl3/build.gradle` khai báo `gearsmith.desktop.DesktopLauncher`. Cả `:lwjgl3:run` và script `frontend/lwjgl3/build/install/lwjgl3/bin/lwjgl3.bat` đều đi qua class này.
- Workspace từng có launcher thủ công `build/r4-desktop/IRONBOUND.bat`, chạy `ironbound.jar` riêng. Kiểm tra nội dung JAR thấy `DesktopLauncher.class` và thiếu `DungeonEncounter` cùng `hero-attack.png`. Vì vậy lối tắt cũ có thể chạy bản trước combat dù đã build Gradle thành công. Đã trỏ lối tắt cục bộ về script phân phối Gradle. JAR cũ vẫn được giữ. Cửa sổ đã mở trước khi build cần khởi chạy lại để nạp bản mới.
- Trước thay đổi, `GearsmithGame.create()` nạp art của phòng F2 ngay khi mở game, và menu dùng nền hầm rèn thử nghiệm. Luồng này nằm ngay trong client libGDX và tồn tại cả khi Node hoặc backend chưa chạy. Giờ màn chính dùng nền Dark Forge của R4. `--developer` mới bật F2 trên Desktop, và tài nguyên phòng thử chỉ nạp khi vào phòng từ chế độ đó.
- Menu chính có **New Game**, **Continue**, **Settings** và **Exit**. Continue hiển thị chưa khả dụng vì chưa có lưu tiến trình. Settings bật hoặc tắt âm thanh trong phiên. Exit đóng bản Desktop. Trên Web, Exit hiển thị trạng thái giới hạn của tab trình duyệt.

## Phân loại

| Nhóm | Thành phần | Bằng chứng và hướng xử lý |
| --- | --- | --- |
| Chiến dịch đang dùng | `Exploration`, `ExplorationView`, `DungeonEncounter`, ảnh và âm trong manifest runtime | Hai cảnh chạy từ JSON xuất. Smith và chuột dùng spritesheet MVP, mốc tiếp xúc dùng thời gian mô phỏng, VFX búa và né dùng atlas combat đã bind, âm thanh dùng các cue R4 |
| Kiểm thử đang dùng | `DeveloperRoom`, `CellarRun`, `smith-motion.png`, `forge-floor.png`, `forge-props.png`, `beetle.png`, vàng/bình và texture ánh sáng | Giữ nguyên asset và luật của ba wave thử nghiệm. Bản phân phối vẫn chứa các file này để có thể bật Developer Mode |
| Art dự thảo và tham chiếu | Atlas VFX cũ ghi superseded, các thử nghiệm vị trí/anchor, ba atlas lớp chưa qua nghiệm thu | Giữ ở `frontend/art-source`. Gán frame/anchor theo bản R4 mới và thử bằng bản chạy trước khi bật trong chiến dịch |
| Phiên bản build cũ | JAR và thư viện trong `build/r4-desktop`, thư mục IDE `bin` | Đều là sản phẩm sinh ra trong máy. Dùng script Gradle làm đầu vào chính thức và đối chiếu classpath trước khi dọn từng thư mục được xác nhận |
| React/Vite và Spring Boot/H2 | Shell của `:html:dist`, tuyến REST `/api/runs`, bảng điểm phòng thử | `:html:standalone` chỉ phụ thuộc `compileGwt`. `:lwjgl3:run` và `installDist` phụ thuộc core/LWJGL3; không gọi npm hay backend. Shell React bật Developer Mode rõ ràng để thử sự kiện `gearsmith:run-finished` và API |
| Bản sao byte | 80 file trong bộ GEARSMITH cũ có SHA-256 trùng bộ nguồn R4; 30 file runtime trong lần kiểm kê trùng byte với nguồn R4 | Nhóm đầu là bản sao tham chiếu cục bộ. Nhóm sau là bản sao có chủ đích để đóng gói, có thể tái xuất bằng importer. Giữ nguyên nguồn, tránh thêm bản ZIP hoặc đầu ra build vào Git |

## Chuỗi manifest và phạm vi nhất quán

Nguồn gameplay hiện hành là `2.4.0-r4-runtime-art-audio`. Importer kiểm tra thứ tự trong asset index và manifest tiến trình.

1. `IRONBOUND_MVP_Asset_Manifest.json`
2. `IRONBOUND_Ch2_Asset_Manifest.json`
3. `IRONBOUND_Ch3_Asset_Manifest.json`
4. `IRONBOUND_Ch4_Asset_Manifest.json`
5. `IRONBOUND_Ch5_Asset_Manifest.json`
6. `IRONBOUND_Cinematic_Manifest.json`
7. `IRONBOUND_Item_Progression_Manifest.json`

Manifest runtime art và âm thanh bổ sung liên kết R4 mà không đổi thứ tự chương. Audit đối chiếu ID cảnh, ID asset và đích chuyển cảnh của cả 19 cảnh. Kết quả kiểm tra dựng hình, sprite, bản đồ, HUD, animation và VFX hiện giới hạn ở hai cảnh chơi được. Cinematic, các cảnh tiếp theo và ba lớp còn lại mới qua đối chiếu đặc tả/tài nguyên. Chất lượng nghe và bản phối âm thanh cần một lượt chơi thực tế.
