# Cốt truyện IRONBOUND

Hàng trăm năm trước, vương quốc Valdren dùng Ember Core để ban sự sống cho máy móc. Đêm Tàn Lửa phá hủy nền văn minh, làm máy móc mất kiểm soát và khiến sinh vật biến dị.

Một thế kỷ sau, một người thợ rèn mất trí nhớ tỉnh dậy bên lò rèn cổ đại. Trại Tro Tàn là nơi người thợ rèn gặp những người còn sống và bắt đầu tìm hiểu chuyện đã xảy ra. Hầm ngục bị lãng quên chứa những manh mối đầu tiên về Ember Core và quá khứ của nhân vật.

Hành trình tiếp tục qua Khu rừng biết thở, Mỏ lửa vĩnh cửu, Thành phố chết và Lò rèn nguyên thủy. Khi các mảnh ký ức được nối lại, nhân vật phát hiện mình là một thực thể cơ khí mang ký ức của người thợ rèn đã chết từ một thế kỷ trước.

## Cảnh và nhiệm vụ canonical

Các ID dưới đây đối chiếu giữa `IRONBOUND_Cot_Truyen_Game.docx`, `R5_NARRATIVE_IMPLEMENTATION.md` và manifest từng chương. Dữ liệu runtime ở `frontend/assets/data/campaign.json`. Nguồn và thứ tự ưu tiên ở [hợp đồng R5](R5_MASTER_CHECKLIST.md).

| Chặng | ID cảnh | Cờ hoặc sự kiện đưa tuyến chính đi tiếp |
| --- | --- | --- |
| Trại Tro Tàn | `camp` | Thợ trưởng giao `mission.camp_awakening`. Cổng Hầm đọc `quest_ember_started`. |
| Chương I | `dungeon_entry`, `holding_hall`, `secret_vault`, `jailer_arena` | `entry_clear`, `hall_clear_and_key`, rồi `jailer_defeated_and_ember_collected` mở ký ức đầu và tuyến rừng. |
| Chương II | `forest_entry`, `forest_relay_path`, `forest_glasshouse`, `forest_boss` | `relay_activated_and_path_clear` và `grove_sentinel_defeated_and_coordinates_collected` nối trạm dẫn, ký ức và tuyến mỏ. |
| Chương III | `mine_entry`, `mine_pressure_hall`, `mine_cooling_station`, `mine_boss` | `pressure_regulated_and_hall_clear` và `furnace_overseer_defeated_and_energy_key_collected` nối van áp suất, ký ức và tuyến thành phố. |
| Chương IV | `city_street`, `city_workshop`, `memory_archive` | `city_workshop_clear_and_console_active` mở đường đến kho. `mission.archive` đi tới sự kiện `smith_identity_revealed`. |
| Chương V | `last_forge_entry`, `last_forge_defense`, `ember_core_arena` | `defense_clear_and_relay_disabled` mở trận cuối. `final_guardian_defeated` mở `mission.final_choice`. |

## Ba kết thúc

| Lựa chọn ở `ember_core_arena` | Điều kiện | Cờ ghi |
| --- | --- | --- |
| Dập tắt (`destroy`) | `final_guardian_defeated` | `ending_destroy` |
| Khôi phục (`restore`) | `final_guardian_defeated` | `ending_restore` |
| Tái sinh (`rebirth`) | `final_guardian_defeated`, `smith_identity_revealed` và đủ năm cờ vật chứng bên dưới | `ending_rebirth` |

| Cảnh | Tương tác | Cờ vật chứng |
| --- | --- | --- |
| `secret_vault` | `collect_blueprint`, `collect_crest` | `blueprint_collected`, `crest_collected` |
| `forest_relay_path` | `collect_relay_record` | `relay_record_collected` |
| `mine_pressure_hall` | `collect_mine_memory` | `mine_memory_collected` |
| `city_street` | `collect_city_record` | `city_record_collected` |

Mỗi save có một ending. Luồng đọc `endingChoice` của manifest Chương V và `epilogues` để dựng hậu truyện theo các nhiệm vụ cá nhân đã hoàn tất. Hồi quy `R5UiSmoke --campaign` đã chạy cả ba lựa chọn và khóa Tái sinh khi thiếu lore trong chiến dịch R5.1 với HP, XP có kiểm soát. Việc chuyển tuyến nội dung sang platformer theo [cổng nghiệm thu](PROGRESS.md).
