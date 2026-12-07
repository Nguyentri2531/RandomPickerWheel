# RandomPickerWheel

RandomPickerWheel có vòng quay chọn người từ danh sách nhập tay và chế độ công bố đội hình thể thao đã lưu trong PostgreSQL. Ở chế độ công bố, ban tổ chức nhập mã rồi công bố từng người theo hạng, từ đội đầu đến đội cuối.

## Luật xếp đội
- Mỗi đội có tối đa 12 điểm chiến lực và ít nhất một người hạng A. Đội B–B–B–B không hợp lệ.
- Quy đổi rank -> chiến lực: A=4, B=3, C2=3, C=2.
- Cầu thủ ở vị trí chuyền hai có rank là C2.  
*Lưu ý: tỉ lệ về số lượng người chơi thuộc các hạng không bằng nhau.

## Chạy ở máy

Cần Java 21, Node.js 24 và Docker.

Trong `backend/`:

```sh
docker compose up -d
./mvnw spring-boot:run
```

Trong `frontend/`, mở một cửa sổ terminal khác:

```sh
npm ci
npm run dev
```

Mở `http://localhost:5173`. Trên Windows, dùng `mvnw.cmd` thay cho `./mvnw`.

Đặt biến môi trường `REVEAL_PIN` cho backend trước khi chạy để bật chế độ công bố. Nhập mã bốn chữ số qua biểu tượng con mắt cuối trang.

## Kiểm thử

- Backend trong `backend/` với `./mvnw spotless:check verify`. Test tích hợp dùng PostgreSQL qua Docker.
- Frontend trong `frontend/` với `npm run lint`, `npm test` và `npm run build`.

## Tài liệu

- [Yêu cầu chia đội](docs/srs/team-draw.md)
- [Hợp đồng API](docs/api/draws.md)
- [Cách tìm phương án cân bằng](docs/decisions/0001-balance-by-rank.md)
- [GitHub và triển khai](docs/ops/deployment.md)
