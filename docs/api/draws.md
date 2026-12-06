# API chia đội

API áp dụng [luật chia đội](../srs/team-draw.md#luật-xếp-đội-trong-readme) cho mọi lượt chia mới.

## Tạo kết quả

`POST /api/draws` nhận `teamCount` (2–16) và `teamSize` (1–16). Chọn một nguồn danh sách bằng cách gửi mảng `players` hoặc đặt `useActivePlayers` là `true` và bỏ trường `players`. Số người phải bằng tích hai giá trị cấu hình và tối đa 32.

Khi gửi `players`, mỗi phần tử có `name` (tối đa 80 ký tự) và `rank` (A, B, C2 hoặc C). Có thể gửi thêm `position` (`SETTER` hoặc `OTHER`) và `fixedTeamNumber` (từ 1 đến số đội). Vị trí `SETTER` được quy về hạng C2. Hạng C2 mặc định có vị trí `SETTER` và không đi cùng `OTHER`.

```json
{
  "teamCount": 2,
  "teamSize": 2,
  "players": [
    { "name": "An", "rank": "A" },
    { "name": "Bảo", "rank": "C" },
    { "name": "Chi", "rank": "A" },
    { "name": "Dũng", "rank": "C2", "position": "SETTER" }
  ]
}
```

Trả `201` gồm `id`, `createdAt`, `scoreGap` và `teams`. Mỗi đội có `number`, `score` và `players`. Trả `400` nếu dữ liệu sai, số người không khớp hoặc không có cách chia thỏa tất cả điều kiện.

## Xem danh sách người đang tham gia

`GET /api/draws/active-players` trả `200` và mảng người chơi đang tham gia. Mỗi phần tử có cùng cấu trúc với phần tử `players` của lượt chia. Khi chọn nguồn này bằng `useActivePlayers`, backend dùng danh sách trong cơ sở dữ liệu tại thời điểm tạo kết quả.

## Mở lại kết quả

`GET /api/draws/{id}` trả `200` với cùng cấu trúc hoặc `404` nếu không tìm thấy. Liên kết kết quả trên frontend chứa mã kết quả. Giữ liên kết trong phạm vi người cần xem danh sách.

Kết quả được tạo trước khi cập nhật luật có thể chứa hạng S hoặc D cùng điểm đã lưu lúc đó.
