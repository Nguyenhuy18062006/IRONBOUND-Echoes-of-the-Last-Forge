# Kiểm thử

## Build

Build chuẩn từ gốc dự án sau khi có Gradle 9.4.1 và phụ thuộc được phép truy cập.

```powershell
.\gradlew.bat :html:standalone :lwjgl3:installDist
```

Cả hai tác vụ đã build thành công với Gradle 9.4.1, JDK 26.0.1 và cache dưới `.gradle/tool-home` trong dự án.

```powershell
$out = (New-Item -ItemType Directory -Force build/r4-check/classes).FullName
$tmp = (New-Item -ItemType Directory -Force build/r4-check/tmp).FullName
$lib = (Resolve-Path frontend/lwjgl3/build/install/lwjgl3/lib).Path
javac -encoding UTF-8 --release 8 -cp "$lib/*" -d $out tools/R4Smoke.java
java --enable-native-access=ALL-UNNAMED "-Djava.io.tmpdir=$tmp" "-Dorg.lwjgl.system.SharedLibraryExtractPath=$tmp" -cp "$lib/*;$out" R4Smoke
```

## Render

- Desktop đã qua smoke test cửa sổ LWJGL3 ẩn ở 640×360. Test lấy pixel ở menu, Trại Tro Tàn và lối vào Hầm ngục để xác nhận khung hình đổi theo cảnh và theo chuyển động.
- Chrome đã chạy bản standalone qua WebGL. Smoke test dùng input bàn phím, chụp các trạng thái menu, trại, nhận nhiệm vụ, cổng, lối vào và quay lại trại. Đối chiếu điểm ảnh với backdrop tương ứng và kiểm tra chữ tiếng Việt trên ảnh chụp.
- Nghiệm thu âm thanh bằng tai trên cả hai nền tảng. Kiểm tra nhạc và ambience bắt đầu sau khi vào trại, dừng khi xuống hầm và phát lại khi quay về.

## Chơi

1. Mở game, nhấn Enter hoặc nút vào trại. Kiểm tra WASD và phím hướng, di chuyển chéo, né và va chạm lò rèn.
2. Đi tới cổng khi chưa gặp thợ trưởng. Nhấn E và xác nhận cổng vẫn khóa.
3. Gặp thợ trưởng, nhấn E rồi đi tới cổng và nhấn E. Xác nhận tới đúng tọa độ đầu Hầm ngục.
4. Đến mép trái, nhấn E để quay về trại. Xác nhận nhiệm vụ vẫn đã nhận.
5. Nhấn Esc rồi Enter. Xác nhận bắt đầu lại và cổng khóa tới khi nhận nhiệm vụ.
6. Về menu và nhấn F2. Chơi cả ba đợt của phòng thử, kiểm tra vàng, bình, cổng thoát và chơi lại.

Smoke test desktop đã xác minh di chuyển qua input mô phỏng, chuẩn hóa đường chéo, né, biên, footprint, nhận nhiệm vụ, khóa cổng sau reset và đi về qua hai cảnh. Chrome đã chơi qua luồng nhận nhiệm vụ, vào hầm và trở về trại. Kiểm thử đủ ba đợt chiến đấu và nghe mix vẫn đang chờ.

Ca kiểm thử né của Smith xác nhận chi phí 20 thể lực, độ trễ hồi 450 ms, hồi 20/giây tới giới hạn và từ chối né khi thiếu thể lực hoặc còn cooldown. Chrome cũng xác nhận thanh thể lực còn khoảng 80% sau một lần né. Kiểm thử trạng thái miễn nhiễm xác nhận mốc từ 40 đến trước 200 ms theo đồng hồ mô phỏng. Giai đoạn hiện tại kiểm tra trạng thái đó độc lập với sát thương.
