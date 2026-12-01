# RandomPickerWheel

Vòng quay chia người đăng ký giải thể thao thành các đội bằng quân số và cân bằng thực lực. Ban tổ chức nhập tên, gán hạng và chọn số đội cùng số người mỗi đội. Sau khi quay có thể gửi liên kết để mở lại kết quả.

Ví dụ, 16 người có thể chia thành 4 đội, mỗi đội 4 người. Điểm thực lực theo hạng là S = 5, A = 4, B = 3, C = 2 và D = 1. Hai cặp S + C và A + B đều có 7 điểm.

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
