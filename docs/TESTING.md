# Kiểm thử

## Build

Build chuẩn từ gốc dự án sau khi có Gradle 9.4.1 và phụ thuộc được phép truy cập.

```powershell
.\gradlew.bat :core:r521Regression :html:standalone :lwjgl3:installDist
python -X utf8 tools/check_runtime_assets.py --jar frontend/lwjgl3/build/install/lwjgl3/lib/lwjgl3.jar --web frontend/html/build/standalone/assets
```

Cả hai tác vụ đã build thành công với Gradle 9.4.1, JDK 26.0.1 và cache dưới `.gradle/tool-home` trong dự án.

Dùng [bộ replay platformer](../tools/qa/README.md) để kiểm đường chạy phát hành, chuyển save và từng chương. Bằng chứng mới nhất ở [tiến độ](PROGRESS.md).

## Kiểm thử lịch sử R4/R5

Các lệnh và điều khiển phía dưới mô tả runtime trước khi hợp nhất. Chạy chúng tại checkpoint lịch sử tương ứng. `CombatSmoke` đã được đưa vào `:core:r521Regression` trên nhánh hiện hành.

```powershell
$out = (New-Item -ItemType Directory -Force build/r4-check/classes).FullName
$tmp = (New-Item -ItemType Directory -Force build/r4-check/tmp).FullName
$lib = (Resolve-Path frontend/lwjgl3/build/install/lwjgl3/lib).Path
javac -encoding UTF-8 --release 8 -cp "$lib/*" -d $out tools/R4Smoke.java tools/CombatSmoke.java
java -cp "$lib/*;$out" gearsmith.game.CombatSmoke
java --enable-native-access=ALL-UNNAMED "-Djava.io.tmpdir=$tmp" "-Dorg.lwjgl.system.SharedLibraryExtractPath=$tmp" -cp "$lib/*;$out" R4Smoke
java --enable-native-access=ALL-UNNAMED "-Djava.io.tmpdir=$tmp" "-Dorg.lwjgl.system.SharedLibraryExtractPath=$tmp" -cp "$lib/*;$out" R4Smoke --developer
```

## Render

- Desktop đã qua smoke test cửa sổ LWJGL3 ẩn ở 640×360. Test lấy pixel ở menu, Trại Tro Tàn và lối vào Hầm ngục để xác nhận khung hình đổi theo cảnh và theo chuyển động.
- Chrome đã chạy bản standalone qua WebGL. Smoke test dùng input bàn phím, chụp các trạng thái menu, trại, nhận nhiệm vụ, cổng, lối vào và quay lại trại. Lượt combat xác nhận chuột, vùng báo chiêu, hiệu ứng búa và HP giảm khi trúng đòn.
- Nghiệm thu âm thanh bằng tai trên cả hai nền tảng. Kiểm tra nhạc và ambience bắt đầu sau khi vào trại, dừng khi xuống hầm và phát lại khi quay về.

## Chơi

1. Mở game, nhấn Enter hoặc nút vào trại. Kiểm tra WASD và phím hướng, di chuyển chéo, né và va chạm lò rèn.
2. Đi tới cổng khi chưa gặp thợ trưởng. Nhấn E và xác nhận cổng vẫn khóa.
3. Gặp thợ trưởng, nhấn E rồi đi tới cổng và nhấn E. Xác nhận tới đúng tọa độ đầu Hầm ngục.
4. Đến mép trái, nhấn E để quay về trại. Xác nhận nhiệm vụ vẫn đã nhận.
5. Nhấn Esc rồi Enter. Xác nhận bắt đầu lại và cổng khóa tới khi nhận nhiệm vụ.
6. Kiểm tra F2 trong menu người chơi không mở phòng thử, Continue ở trạng thái chưa khả dụng và Settings bật/tắt âm thanh. Mở Developer Mode riêng bằng `--developer`, nhấn F2 rồi chơi cả ba đợt, kiểm tra vàng, bình, cổng thoát và chơi lại.
7. Hạ một chuột bằng phím F. Kiểm tra nhận 18 EXP, quay về trại rồi trở lại hầm và xác nhận chuột đã hạ vẫn nằm yên, EXP giữ nguyên. Tạo New Game để kiểm tra EXP trở về 0.

Smoke test desktop xác minh di chuyển, né, đòn F trúng chuột qua input mô phỏng, biên, footprint, nhận nhiệm vụ, khóa cổng sau reset và đi về qua hai cảnh. Chrome đã chơi qua luồng nhận nhiệm vụ, vào hầm và trở về trại. Ca mô phỏng F2 dùng vị trí ban đầu có kiểm soát cho từng đợt, sau đó chạy vòng lặp thật để kiểm tra đòn trúng, phát vàng/bình một lần, mở cổng sau đợt ba, thắng, chơi lại và thua khi đứng yên. Lượt chơi tay trọn phòng F2 và nghe mix vẫn chờ nghiệm thu.

Ca kiểm thử né của Smith xác nhận chi phí 20 thể lực, độ trễ hồi 450 ms, hồi 20/giây tới giới hạn và từ chối né khi thiếu thể lực hoặc còn cooldown. Ca combat đối chiếu đòn một lần tại mốc tiếp xúc, giới hạn ba mục tiêu, vật cản, hủy tích lực sớm, tích lực tối đa, đỡ trước mặt/sau lưng, vỡ thế đỡ khi thiếu thể lực, parry và phản đòn. Chuột đánh trượt trong cửa sổ miễn nhiễm 40–200 ms theo đồng hồ mô phỏng và gây sát thương trở lại sau đó.

JDK 26.0.1 phát cảnh báo API native của Gradle, phản xạ của GWT và JNI/deprecation của LWJGL3. GWT cũng từ chối `clone()` trên mảng đối tượng ở đường vẽ, đã thay bằng `System.arraycopy` và kiểm tra lại bằng build web. Các phiên bản công nghệ vẫn giữ nguyên.

## Lướt né R5

Sau khi build, biên dịch `tools/R5UiSmoke.java` vào thư mục lớp kiểm thử, dùng thư viện từ bản Desktop hoặc thư mục `app` của app-image. Truyền các tham số sau cho `R5UiSmoke`.

| Tham số | Xác minh |
| --- | --- |
| `960 build/r5-check/dash-speed-lwjgl 0 --dodge` | So Space với tốc độ đi ở đầu động tác, đo 128 px khi đường trống, chụp VFX, kiểm tra 20 thể lực, khóa nhấn dồn, đổi hướng, va chạm lửa trại và biên sàn. |
| `960 build/r5-check/dash-speed-training 0 --tutorial` | Lướt ra khỏi vòng cảnh báo rồi trở lại đỡ gần bia. Dùng lần lượt chỉ số `0` đến `3` và thư mục ảnh riêng để kiểm tra đủ bốn lớp. |
