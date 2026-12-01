# RandomPickerWheel — hướng dẫn làm việc

Trả lời bằng tiếng Việt. Tên biến, lớp và commit message dùng tiếng Anh.
Người phụ trách tự xem diff, chạy kiểm thử và thực hiện commit, push, merge hoặc mở PR.
Không thêm dòng đồng tác giả, chữ ký công cụ hoặc ghi công tự động vào commit, PR và tài liệu.

- Đọc `docs/srs/team-draw.md` và hợp đồng trong `docs/api/` trước khi đổi hành vi.
- Giữ bộ chia đội ở backend. Frontend nhập cấu hình, gọi API và hiển thị kết quả.
- Kiểm tra cấu hình và hạng ở biên API, dùng DTO dạng record. Thay đổi schema bằng migration Flyway mới.
- Dùng Testcontainers cho kiểm thử PostgreSQL. Không bỏ kiểm thử để CI xanh.
- Dùng `frontend/AGENTS.md` khi sửa giao diện. Chữ hiển thị viết tiếng Việt.
- Giữ thông tin kết nối trong biến môi trường của dịch vụ. Không đưa thông tin xác thực vào repo.
