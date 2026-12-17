# Kiểm kê tài nguyên R4

Bản nguồn nhập nằm dưới `frontend/art-source/release-r4/`. Gói bổ sung R4 được giải nén tại asset root của bộ nhập, đúng cây tương đối `runtime/`, `audio/` và `1. Characters (Heroes)/`. Bản ZIP ngoài, ZIP lồng và cây nguồn cũ vẫn có trong dự án.

| Nhóm | Kiểm kê | Trạng thái |
| --- | --- | --- |
| Hình ảnh | 211 PNG. 184 RGBA, 27 RGB và 161 có ít nhất một pixel alpha dưới 255 | PNG đều giải mã được. Tọa độ nguồn, alpha và bố cục gameplay còn cần kiểm tra trong engine |
| Cảnh | 19 cảnh trong MVP và bốn manifest bổ sung | Hai cảnh đầu có renderer và va chạm. Enemy spawn, bẫy, loot và phần lớn tương tác đang chờ triển khai |
| Cinematic | 7 hình khai báo trong manifest cinematic, ảnh kết thúc thuộc Chương V | Storyboard ảnh tĩnh có subtitle và timing dự kiến |
| Runtime art R4 | 4 atlas preview có 204 frame unique và 28 thành phần VFX | Dùng native MVP cho Smith cầm búa. Shared guard/dodge/hurt/defeat có pose giữ. Cần nghiệm thu anchor, socket, nhịp và khả năng đọc đòn |
| Âm thanh R4 | 7 loop nhạc OGG, 6 ambience OGG, 32 SFX WAV | Prototype. WAV đọc được header, SHA-256 khớp khi có khai báo. Camp đang phát thử hai loop. Mix, loop và chất lượng nghe chưa nghiệm thu |
| Đặc tả | 10 JSON, 3 Markdown, 2 DOCX | Gameplay `2.4.0-r4-runtime-art-audio`. Nội dung chiến dịch và quy tắc đã duyệt, nhiều trị số và bố cục còn ở trạng thái cần playtest |

`python -X utf8 tools/import_r4.py` phân tích JSON, thử mở ảnh/WAV, kiểm tra 170 đường dẫn được khai báo bằng trường `path` và đối chiếu kích thước hoặc SHA-256 nếu manifest có các trường tương ứng. Lần nhập này có 0 sai lệch trong các kiểm tra trên, bao gồm liên kết đạo cụ, quái, lối ra và nhiệm vụ với ID đã khai báo. Bảng tiến trình chứa đủ 19 nhiệm vụ cảnh, 3 nhiệm vụ đồng hành, 77 vật phẩm và 31 công thức.

Các nguồn chưa sẵn sàng phát hành gồm pose chuyển động dùng chung dạng đơn, bộ icon được codex đánh dấu đang chờ, VFX chưa có nhịp runtime và nhạc chưa qua nghe thử trong game. Tích hợp theo ID đã khai báo và kiểm tra điểm neo, vùng báo đòn, góc lật cùng khả năng đọc ở tỷ lệ thực. Bitmap tiếng Việt của client được xuất từ Noto Sans và đi kèm [giấy phép SIL OFL 1.1](../frontend/assets/exploration/licenses/NotoSans-OFL.txt).

Git theo dõi cây nguồn R4 đã giải nén, manifest và runtime đã xuất. ZIP ngoài khoảng 184 MiB, ZIP lồng và bộ tham chiếu cũ tiếp tục nằm trên máy. Tệp lớn nhất được chọn cho commit khoảng 3,15 MiB. Các tệp runtime trùng byte với nguồn R4 dùng chung Git blob.
