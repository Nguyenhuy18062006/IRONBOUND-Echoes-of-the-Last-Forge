# Hướng dẫn tài nguyên

## Font giao diện

Runtime nạp một atlas Noto Sans và một atlas Cormorant Garamond từ `frontend/assets/fonts`. Cả hai có glyph tiếng Việt dựng sẵn và giấy phép OFL trong cùng thư mục. Tệp TTF nguồn chỉ dùng cho bước sinh atlas. [Noto Sans](https://github.com/google/fonts/tree/main/ofl/notosans) · [Cormorant Garamond](https://github.com/google/fonts/tree/main/ofl/cormorantgaramond).

Tạo lại atlas bằng `python -X utf8 tools/stage_ui_fonts.py <NotoSans-variable.ttf> <CormorantGaramond-variable.ttf>` với Pillow và fontTools. Chuẩn runtime là BMFont ở mật độ 2×. `UiFonts` quản lý hai texture và giải phóng chúng khi đóng game.

## Nhập gói bàn giao

1. Ghi vị trí, kích thước và SHA-256 của ZIP. Kiểm tra danh sách checksum nếu gói có kèm. Để bản giải nén thử trong `build/handoff/`.
2. Nhập các asset, manifest, shader và tài liệu thực dùng. Ghép JSON theo khóa và kiểm tra nhập lại cho kết quả giống nhau. Giữ đường dẫn của các tài nguyên đang được dùng.
3. Đối chiếu tham chiếu Java, JSON, atlas, shader, Gradle, dữ liệu chiến dịch và các đường nạp động. Kiểm đóng gói và mở game trên Desktop/Web. Một tệp trùng byte vẫn cần giữ nếu đường dẫn của nó đang được dùng.
4. Sau khi xác minh bản gốc cùng phiên bản trên Google Drive và tích hợp đã qua kiểm thử, dọn ZIP cục bộ và bản giải nén tạm trong dự án. Dọn build cũ hoặc replay trùng đã có bằng chứng thay thế. Giữ bản sao lưu duy nhất, save, tài liệu thiết kế, source và bằng chứng đang chờ nghiệm thu.
5. Ghi dung lượng trước/sau và các mục đã dọn trong checkpoint hiện hành. Để ZIP, lớp biên dịch, cache và đầu ra QA dưới các đường dẫn đã có trong `.gitignore`.

## Kiểm kê

Tư liệu trước đây nằm tại `frontend/art-source/GEARSMITH Pixel Art Assets/`. Bảng dưới mô tả riêng bộ cũ gồm **79 PNG và 1 DOCX**. Kiểm tra bằng giải mã PNG, xét cực trị alpha và so SHA-256 của cả 80 tệp. Kết quả không có tệp giống hệt theo byte. Xem [kiểm kê R4](ASSET_AUDIT.md) cho bộ mới và file ZIP ở gốc.

| Nhóm | PNG | Kích thước | PNG có ít nhất một pixel trong suốt | Xử lý |
| --- | ---: | --- | ---: | --- |
| Nhân vật | 28 | 27 ảnh 1024×1024, 1 ảnh 1344×756 | 27 | Ảnh Smith đứng, chạy, đánh, né, trúng đòn và thắng là từng tư thế. Cần cắt, căn chân và tạo thêm frame nếu sử dụng. |
| Vũ khí | 15 | 14 ảnh 1024×1024, 1 ảnh 1344×756 | 14 | Dùng làm nguồn icon sau khi cắt và chuẩn hóa điểm cầm. |
| Quái và boss | 7 | 6 ảnh 1024×1024, 1 ảnh 1344×756 | 6 | Bọ đã có bản cắt runtime. Tư liệu còn lại cần đóng frame chuyển động và tư thế báo đòn. |
| Vật phẩm, rune, chế tạo | 16 | 1024×1024 | 8 | Vàng và bình máu đã có bản runtime. Tám ảnh alpha đặc, gồm bình máu gốc, cần tách nền khi dùng làm icon. |
| VFX | 6 | 1024×1024 | 2 | Tách hiển thị theo từng hiệu ứng, bổ sung chuỗi frame. |
| Biome | 5 | 1344×756 | 0 | Có thể dùng làm phông minh họa đủ khung hoặc tư liệu màu sắc. Map có thể đi cần tileset, layer và collision riêng. |
| UI/HUD | 1 | 864×1152 | 0 | Catalog tham chiếu. Thiết kế lại từng thành phần cho nhận diện IRONBOUND. |
| Tổng hợp | 1 | 1344×756 | 0 | Dùng để tra cứu. |

Ảnh nguồn đều ở mode RGBA. Cột alpha mô tả dữ liệu pixel thật, vì có file RGBA nhưng mọi pixel đều có alpha 255. DOCX mô tả cơ chế, kiến trúc và đồ họa của game tham chiếu. Dùng thông tin kỹ thuật làm tư liệu và giữ nhận diện game độc lập. Ghi nhận quyền sử dụng từng asset trước khi phát hành công khai.

## Runtime đang dùng

| Đường dẫn dưới `frontend/assets` | Kích thước | Vai trò |
| --- | --- | --- |
| `characters/smith-motion.png` | 384×108 RGBA | Atlas prototype F2, ô 32×36, 12 cột và 3 góc nhìn. `DeveloperRoom` dùng khi chạy shell thử nghiệm React/GWT. |
| `maps/forge-floor.png` | 672×400 RGB | Sàn và tường phòng hầm rèn, hiển thị gấp đôi. |
| `props/forge-props.png` | 144×40 RGBA | Đe, xe quặng, thùng dụng cụ, ô 48×40. |
| `enemies/beetle.png` | 87×59 RGBA | Bọ từ tư liệu nguồn, dùng bản đã cắt. |
| `items/gold.png`, `items/potion.png` | 32×24, 22×32 RGBA | Chiến lợi phẩm. |
| `effects/light.png` | 80×80 RGBA | Ánh lò, bóng và hiệu ứng đánh. |

Tạo thư mục `bosses`, `weapons`, `equipment`, `runes`, `tilesets`, `backgrounds`, `npc`, `ui`, `audio` và `fonts` khi có tệp runtime thực tế. Dùng tên tiếng Anh chữ thường với dấu gạch nối.

## Đặc tả bổ sung cho MVP

| Tài nguyên | Định dạng và kích thước khởi điểm | Nội dung cần tạo |
| --- | --- | --- |
| Thợ rèn | PNG RGBA, ô 48×48, chung baseline bàn chân | Idle 4 frame, chạy 6–8, đánh thường 6, né 6, trúng đòn 3. Tạo hướng trước, sau và ngang, lật ngang khi hợp lý. |
| Quái và boss Chương I | PNG RGBA, ô quái 48×48 và ô boss 96×96 | Đi, báo đòn, đánh, trúng đòn và chết. Đặt kích thước hitbox theo gameplay. |
| Trại Tro Tàn và hầm ngục | Tileset PNG RGBA theo lưới 32×32, map Tiled `.tmx` hoặc định dạng xuất đã kiểm tra | Sàn, tường, cổng, bẫy, song sắt, góc nối, phần che phía trước và dấu va chạm. |
| NPC, chân dung | Sprite PNG RGBA 48×48, chân dung 96×96 | Thương nhân, NPC nhiệm vụ và tư thế đứng. |
| Icon vật phẩm và rune | PNG RGBA 32×32, lề 1–2 px | Nguyên liệu, rune, vũ khí và trạng thái trang bị. |
| VFX | PNG RGBA, ô 64×64, 4–8 frame | Va đập búa, bụi né, Ember và dấu hiệu bẫy. |
| Âm thanh và font | OGG/WAV và font bitmap PNG + FNT | Bước chân, búa, cửa, lò rèn, âm nền và ký tự tiếng Việt. |

Khi xuất từ công cụ tạo ảnh, giữ kích thước ô và điểm neo nhất quán. Để riêng các frame theo hàng có thứ tự rõ ràng. Kiểm tra viền alpha trên cả nền sáng lẫn tối.
