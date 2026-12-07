# GitHub và triển khai

## Khởi tạo trên GitHub

1. Người phụ trách kiểm tra thay đổi và đưa commit đầu tiên lên `main` và `develop`. Đặt nhánh mặc định là `develop`.
2. Thêm người duyệt có quyền phù hợp. `CODEOWNERS` hiện trỏ đến chủ repo. Để chủ repo cũng mở được PR có duyệt, cần thêm ít nhất một thành viên khác.
3. Mở PR thử vào `develop` và PR phát hành thử vào `main`. Sau khi tích hợp Vercel, xác nhận hai loại PR đều nhận được đủ năm check. Đặc biệt kiểm tra `Vercel Preview Comments` trên PR từ `develop` vào `main`.
4. Mở ruleset `Review and CI` đã soạn cho `main` và `develop` hoặc nhập `.github/branch-ruleset.json` nếu thiết lập trên repo khác. Xác nhận cấu hình yêu cầu PR, một lượt duyệt, duyệt lại khi có commit mới và xử lý hết thảo luận. Xác nhận ruleset chặn xóa và force push. Chọn ứng dụng đã gửi từng check làm nguồn rồi bật ruleset.
5. Kiểm tra nút merge bị khóa khi thiếu lượt duyệt hoặc còn check chưa đạt. Khi clone repo, dùng `git config core.hooksPath .githooks` nếu nhóm dùng hook kiểm tra tại máy.

## Neon và Render

1. Tạo hai cơ sở dữ liệu PostgreSQL độc lập trên Neon cho staging và production.
2. Nối Render với repo qua GitHub và tạo Blueprint từ `render.yaml`. Cấu hình dịch vụ theo nhánh `develop` và `main`.
3. Đặt `DATABASE_URL` theo dạng JDBC `jdbc:postgresql://HOST/DB?sslmode=require`, cùng `DATABASE_USER` và `DATABASE_PASSWORD` tương ứng trong Render. Dùng hostname trực tiếp của Neon cho dịch vụ chạy Flyway.
4. Đặt `CORS_ORIGINS` theo URL frontend đã cấp. Production dùng URL production. Staging chấp nhận URL staging và mẫu tên Preview giới hạn trong dự án. Các giá trị cách nhau bằng dấu phẩy. Kiểm tra domain thực tế trước khi lưu.
5. Đặt `REVEAL_PIN` trong biến môi trường của từng backend dùng chế độ công bố.
6. Kiểm tra `/actuator/health` trả `UP` ở mỗi môi trường. Gói Render Free có thể mất thời gian khởi động lại sau khi rảnh.

## Vercel

1. Kết nối GitHub, chọn Vite và đặt Root Directory là `frontend`. Đặt Production Branch là `main`.
2. Đặt `VITE_API_URL` trong Preview trỏ đến API staging. Đặt giá trị tương ứng trong Production trỏ đến API production. Triển khai lại sau khi đổi biến.
3. Bật Preview Comments và kiểm tra check tương ứng xuất hiện trên PR thử.

## Nghiệm thu

Mở ô mã ở cuối trang, nhập mã công bố và kiểm tra vòng quay có thể lọc theo hạng. Công bố 24 người theo thứ tự Đội 1 đến Đội 6. Đối chiếu mỗi đội có đúng bốn người theo chỉ định trong PostgreSQL. Tải lại trang, nhập lại mã và kiểm tra tiến độ bắt đầu từ Đội 1.

Kiểm tra trực tiếp API bằng Node.js 24 từ thư mục gốc:

```sh
node scripts/smoke-deployment.mjs https://<api-host>
```

Script dùng 16 người mẫu với đủ bốn hạng và lưu một lượt quay trên môi trường được chọn.
