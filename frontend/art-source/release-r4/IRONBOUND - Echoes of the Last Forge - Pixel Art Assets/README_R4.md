# IRONBOUND — Runtime Art & Audio R4
Giải nén thư mục này vào asset root của bộ IRONBOUND hiện có. Đây là **gói bổ sung**, không phải toàn bộ trò chơi. Giữ nguyên đường dẫn và không đổi tên file.
1. Đọc chuỗi manifest chính (MVP → Ch2–5 → Cinematic → Item Progression r4).
2. Đọc runtime/Runtime_Art_Manifest.json và audio/Audio_Manifest.json; dùng đường dẫn tương đối asset root. JSON có hash SHA-256, kích thước, rect/anchor và binding ID.
3. Thư mục 1. Characters (Heroes) có 4 atlas source mới (64 pose). Source cũ vẫn nằm trong gói Drive trước.
4. runtime/heroes: 4 atlas preview (204 frame unique), cell 128×128, body đứng khoảng 48px, anchor [64,94]; native Smith hammer vẫn dùng MVP. Chưa test trong engine; giữ dev flag tới khi nghiệm thu. Shared guard/dodge/hurt/defeat là pose đơn, không phải animation dài.
5. runtime/vfx: 28 component tĩnh; render bằng engine theo event, không dùng để tính damage/hitbox.
6. audio: 45 asset original procedural prototype (7 music + 6 ambience OGG; 32 SFX WAV). Các loop giải mã đúng sample count; chưa nghe/cân mix trong game. SFX không gắn sát thương; ưu tiên telegraph và volume tùy chỉnh.
7. Không có source code game trong gói. Không thay đổi các gameplay rule đã phê duyệt.
