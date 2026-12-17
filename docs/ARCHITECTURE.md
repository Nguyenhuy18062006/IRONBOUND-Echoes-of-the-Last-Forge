# Kiến trúc

Dự án dùng một Gradle Wrapper và tái sử dụng workspace hiện tại. Ba module Game Client nằm dưới `frontend/`, dùng cùng tài nguyên runtime. Giữ đường dẫn này trong Foundation vì Gradle, React và build demo hiện có cùng tham chiếu tới cấu trúc đó.

| Phần | Trách nhiệm |
| --- | --- |
| `frontend/core` | `GearsmithGame` điều phối menu và chiến dịch. `Exploration` quản lý tọa độ, va chạm và nhiệm vụ, còn `ExplorationView` nối JSON, input, hiển thị và âm thanh với libGDX. `DeveloperRoom` chứa trình bày phòng thử có mô phỏng `CellarRun`, chỉ khởi tạo khi Developer Mode được bật và người dùng nhấn F2. |
| `frontend/html` | Launcher GWT, preload asset, phát hành web tĩnh tại `:html:standalone` và đóng gói bản có React tại `:html:dist`. |
| `frontend/lwjgl3` | Launcher desktop và bản phân phối có asset trên classpath. |
| `frontend` | Shell React/Vite thử nghiệm. Khi được bật, launcher chuyển kết quả sang shell bằng sự kiện JS ở ranh giới web. |
| `backend`, `database` | Thử nghiệm kết quả REST/JDBC với H2 và cấu hình MySQL. Không tham gia đường chạy client độc lập. |
| `docs` | Thiết kế, tiến độ và đặc tả tài nguyên. |

Hai đường chơi dùng bước mô phỏng 120 Hz. `Exploration` chỉ phụ thuộc Java và nhận trục di chuyển cùng yêu cầu tương tác. Khi triển khai combat, tách thời điểm commit, damage và phần thưởng khỏi animation, âm thanh và VFX. Boss, inventory, forge, quest và save/load sẽ nhận dữ liệu theo từng giai đoạn trong lộ trình.

`DodgeAction` giữ thể lực, độ trễ hồi, cooldown và cửa sổ miễn nhiễm. `ExplorationView` đọc các trị số MVP từ JSON đã xuất và chọn frame né theo cùng bộ đếm thời gian. Thời lượng hoạt ảnh lấy từ bốn frame Smith, cự ly né gần với bản khám phá trước.

`DungeonEncounter` xử lý mẫu đòn búa, tích lực, đỡ/phản đòn, HP và AI chuột ở lối vào. Mô phỏng dùng vùng đánh theo hướng và đường cắn hình dải. Sprite, marker báo chiêu và âm thanh đọc các mốc hoặc kết quả từ mô phỏng. Thông số trang bị khởi đầu của Smith và thông số chuột lấy từ manifest tiến trình. Đòn tích lực và phản đòn hiện dùng tầm đánh của búa đang trang bị, phản đòn dùng hệ số đòn thường.

## Bản đồ

Trại và khu đi thử lối vào dùng JSON xuất từ manifest MVP. `tools/import_r4.py` giữ lưới, tọa độ chân, các ô sprite, vùng đi lại, footprint và điều kiện chuyển cảnh. Hệ tọa độ gốc trên trái, chân của nhân vật và đạo cụ dùng để sắp thứ tự vẽ. Render dùng khung 640×360, anchor theo dữ liệu và lọc nearest-neighbor. Có thể bổ sung bộ xuất từ Tiled khi cần chỉnh layer bằng trình biên tập.

Phòng chiến đấu Developer Mode dùng cam cuộn của prototype. Hai cảnh R4 đầu tiên đều vừa khung 640×360. Xem [rà soát client](CLIENT_AUDIT.md) để đối chiếu launcher, manifest và phạm vi tài nguyên.
