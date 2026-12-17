# Công nghệ

| Lớp | Hiện tại | Định hướng |
| --- | --- | --- |
| Game Client | Java, LibGDX 1.13.1, GWT 2.12.2, LWJGL3 và Gradle 9.4.1 | Cùng luật gameplay cho Web và Desktop |
| Giao diện ngoài gameplay | React 19, Vite 8, JSX và CSS trong demo | React, TypeScript, Vite, Tailwind CSS cho trang chủ, menu, đăng nhập, lobby và quản lý |
| Backend | Demo Spring Boot, REST và JDBC | Spring Boot, Spring Security, REST, WebSocket và Spring Data JPA |
| Database | Demo H2, có cấu hình MySQL | MySQL cho tiến trình và dữ liệu online |
| Triển khai | HTTP local cho phòng thử | Docker, Docker Compose, Nginx và GitHub Actions sau khi gameplay và online đã ổn định |

Gradle 9.4 hỗ trợ chạy trên Java 26. Workspace sử dụng JDK 26.0.1. Mã client dùng `--release 8` để bám cấu hình LibGDX/GWT hiện có, đồng thời hạn chế API chỉ có trên JVM. Kiểm tra sự tương thích thực tế bằng cả build GWT và bản phân phối LWJGL3. Phần React có thể tiếp tục nâng cấp ở giai đoạn tích hợp mà không tác động tới task GWT độc lập.

[Gradle 9.4](https://docs.gradle.org/9.4.0/release-notes.html) · [LibGDX HTML5/GWT](https://libgdx.com/wiki/html5-backend-and-gwt-specifics) · [GWT Release Notes](https://www.gwtproject.org/release-notes.html)
