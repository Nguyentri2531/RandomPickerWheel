# Lược đồ bảng người chơi và dữ liệu khởi tạo

## Cấu trúc bảng `players`

Migration `V202612062205__create_players.sql` khởi tạo bảng `players` với các trường:

| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
| :--- | :--- | :--- | :--- |
| `id` | `SERIAL` | `PRIMARY KEY` | Mã định danh tự tăng của người chơi |
| `name` | `VARCHAR(80)` | `NOT NULL` | Tên hiển thị trên vòng quay và danh sách đội |
| `rank` | `VARCHAR(2)` | `NOT NULL`, `IN ('A', 'B', 'C', 'C2')` | Hạng chiến lực (`A` = 4, `B` = 3, `C2` = 3, `C` = 2) |
| `is_active` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Trạng thái tham gia đợt chia đội hiện tại |
| `fixed_team_number` | `INT` | `NULL`, `>= 1` | Số thứ tự đội chỉ định trước (nếu có) |

## Dữ liệu khởi tạo và quy tắc đọc

- Migration `V202612062210__seed_players.sql` nạp sẵn danh sách 24 người chơi mặc định cho giải đấu.
- Migration `V202612080001__assign_player_teams.sql` gán đủ 24 người vào 6 đội, mỗi đội 4 người.
- Backend đọc các bản ghi có `is_active = TRUE` sau khi xác nhận mã. Mỗi người được công bố vào đội mang số `fixed_team_number` đã lưu. Hạng C2 thể hiện vị trí chuyền hai.
- Bảng `draws` lưu lịch sử kết quả của API chia đội. Phiên công bố giữ tiến độ trong bộ nhớ của backend.
