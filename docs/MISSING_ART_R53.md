# Tài nguyên cần bổ sung hoặc duyệt trong runtime

| Asset hoặc animation | Khung và vấn đề cần duyệt | Minh họa |
| --- | --- | --- |
| `r53.hero.smith.motion/combo_1`, vũ khí lớp | Atlas frame 13 là mốc active. Khi đánh chuột ở sát chân, đầu búa trên cao hơn tia chạm ở thân chuột. Cần tư thế hoặc nhánh đòn quét thấp nếu thiết kế yêu cầu búa chạm mục tiêu thấp trực tiếp. | `build/r53-visual/desktop/lite/impact.png` |
| Idle combat và kiệt sức cho cả bốn lớp, native/bow/magic | Bốn pose idle thường đã dùng lại với nhịp khác nhau. Cần pose thủ và thở gấp riêng cho mỗi tổ hợp nếu muốn đọc rõ sự khác biệt ở mức hình thể, đặc biệt chuyển vai, ngực và phụ kiện với chân trụ giữ nguyên. | `build/r531-qa/idle/` |
| `r53.hero.*.motion/dash_ground`, frame 0–7 | R5.3.1 rút tư thế vươn quá dài của Smith, Runebound và Gadgeteer ở F5 (atlas frame 4). Đối chiếu hai hướng trong game trước khi đặt thêm pose. Rogue dùng đủ tám frame gốc. | `build/r531-qa/dash/`, `build/r531-qa/delta-F5.jpg` |
| Arena Lò Rèn Cuối và khung Forge của concept | Phòng thử dùng sân Hầm chung để kiểm boss. Cần art arena dành riêng gồm các lớp sàn phản sáng, lò chảy và tiền cảnh máy móc. Hình Forge từ chiến dịch R5 cho thấy sẵn viền kim loại và icon vật phẩm, còn thiếu bố cục ba vùng dành cho chân dung/trang bị, lưới đồ và thông số nâng cấp. | `build/r53-visual/desktop/enemies/enemy.final_forge_guardian-attack.png`, `build/r531-qa/combat/campaign-r5-fixture/forge.png` |

Các socket trong 24 frame chỉnh sửa là mốc hình ảnh ứng viên. Duyệt từng frame VFX Off và Lit, đối chiếu chân, tay cầm và vũ khí trước khi thay pose khác.
