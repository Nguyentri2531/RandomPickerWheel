# RandomPickerWheel

Vòng quay chia người đăng ký giải thể thao thành các đội bằng quân số và cân bằng thực lực. Ban tổ chức nhập tên, gán rank và chọn số đội cùng số người mỗi đội. Sau khi quay có thể gửi liên kết để mở lại kết quả.
## Luật xếp đội
- Tổng chiến lực của một đội không vượt quá 12 điểm và đội không được thiếu cầu thủ rank A trở lên(VD: B-B-B-B là không hợp lệ)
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

## Kiểm thử

- Backend trong `backend/` với `./mvnw spotless:check verify`. Test tích hợp dùng PostgreSQL qua Docker.
- Frontend trong `frontend/` với `npm run lint`, `npm test` và `npm run build`.

## Tài liệu

- [Yêu cầu chia đội](docs/srs/team-draw.md)
- [Hợp đồng API](docs/api/draws.md)
- [Cách tìm phương án cân bằng](docs/decisions/0001-balance-by-rank.md)
- [GitHub và triển khai](docs/ops/deployment.md)
