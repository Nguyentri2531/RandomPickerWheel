# API chia đội

Trang này mô tả hợp đồng API đang chạy. Các luật xếp đội bổ sung trong README được ghi tại [yêu cầu chia đội](../srs/team-draw.md#luật-xếp-đội-trong-readme). API hiện vẫn nhận hạng D và chưa có trường vị trí người chơi hoặc kiểm tra các ràng buộc mới.

## Tạo kết quả

`POST /api/draws` nhận JSON gồm `teamCount`, `teamSize` và `players`. Một phần tử `players` có `name` (tối đa 80 ký tự) và `rank` (S, A, B, C hoặc D).

```json
{
  "teamCount": 2,
  "teamSize": 2,
  "players": [
    { "name": "An", "rank": "S" },
    { "name": "Bảo", "rank": "C" },
    { "name": "Chi", "rank": "A" },
    { "name": "Dũng", "rank": "B" }
  ]
}
```

Trả `201` gồm `id`, `createdAt`, `scoreGap` và `teams`. Mỗi đội có `number`, `score` và `players`. Trả `400` nếu dữ liệu sai hoặc số người không khớp.

## Mở lại kết quả

`GET /api/draws/{id}` trả `200` với cùng cấu trúc hoặc `404` nếu không tìm thấy. Liên kết kết quả trên frontend chứa mã kết quả. Giữ liên kết trong phạm vi người cần xem danh sách.
