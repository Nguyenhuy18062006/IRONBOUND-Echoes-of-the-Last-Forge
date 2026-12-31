# Bàn giao checkpoint R5.3.1

- Nhánh phát triển `r521/architecture-refactor`. Commit runtime đã build từ clone sạch là `3b45f342aced8e65c45069cf44b7bc7695f9d102`. Hai thay đổi cục bộ có sẵn `tools/R4Smoke.java` và `tools/import_r4.py` được giữ riêng.
- Đối chiếu HEAD cục bộ và ref trên GitHub ở `build/r531-qa/git-verification.txt`.
- Build từ gốc repo bằng `gradlew.bat :core:r521Regression :lwjgl3:installDist :lwjgl3:stagePlatformerPreview :html:standalone`. Lệnh đóng gói Windows nằm trong `tools/package_r5_windows.ps1`. Bản thử Windows ở `build/windows-release/IRONBOUND-R53/IRONBOUND-R53.exe`.
- Video và trace QA ở `build/r531-qa`. Baseline R5.3 ở `build/r53-visual`. Xem [số đo và lệnh kiểm](QA_R53.md) cùng [kiểm kê](CLEANUP_R53.md).
- Bước tiếp theo là duyệt chuyển động từ replay A/B, chốt lựa chọn mặc định với chủ dự án, kiểm các frame chạm còn lệch, parry/recovery và các phase boss. Cổng bốn lớp quyết định thời điểm chuyển bản đồ. Kiểm thử nhánh chiến dịch và save trước bước hợp nhất asset theo chức năng.
