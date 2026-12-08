# API chia đội

API áp dụng [luật chia đội](../srs/team-draw.md#luật-xếp-đội-trong-readme) cho mọi lượt chia mới.

## Tạo kết quả

`POST /api/draws` nhận `teamCount` (2–16), `teamSize` (1–16) và mảng `players` do người gọi cung cấp. Số người phải bằng tích hai giá trị cấu hình và tối đa 32.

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

## Công bố đội hình đã lưu

- `POST /api/reveals` nhận `pin` gồm bốn chữ số. Khi mã đúng, trả mã phiên `id`, cấu hình, danh sách tên và hạng, cùng tiến độ hiện tại. Backend giữ thông tin đội chỉ định trong phiên.
- `POST /api/reveals/{id}/next` nhận `rank` trong `availableRanks` và trả người tiếp theo cùng mã `selectionId`. Các lượt đi theo hạng A, B, C, C2 rồi theo số đội trong từng hạng. Gọi lại cùng hạng khi lượt còn chờ sẽ trả cùng lượt.
- `POST /api/reveals/{id}/confirm` nhận `name` và `selectionId` của lượt cần xác nhận. Trả tiến độ gồm `teamNumber` và `availableRanks`. `teamNumber` là `null` khi hoàn thành. Phiên bản giao diện cũ có thể gửi riêng `name`.
- `POST /api/reveals/{id}/cancel` nhận `selectionId` và hủy lượt đang chờ. API trả tiến độ hiện tại và giữ nguyên quân số. Yêu cầu hủy lặp lại không ảnh hưởng đến lượt mới.

Phiên hết hạn sau hai giờ hoặc khi backend khởi động lại. Tải lại trang và nhập lại mã để tạo phiên mới.

## Mở lại kết quả

`GET /api/draws/{id}` trả `200` với cùng cấu trúc hoặc `404` nếu không tìm thấy. Liên kết kết quả trên frontend chứa mã kết quả. Giữ liên kết trong phạm vi người cần xem danh sách.
