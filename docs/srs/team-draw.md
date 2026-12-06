# Chia đội thể thao

## Luật xếp đội trong README

- Tổng chiến lực của mỗi đội tối đa 12 điểm.
- Mỗi đội phải có ít nhất một người hạng A. Đội chỉ gồm cầu thủ hạng B trở xuống không đáp ứng yêu cầu này.
- Thang chiến lực được nêu trong README là A = 4, B = 3, C2 = 3 và C = 2. Người chơi ở vị trí chuyền hai được xếp là C2.
- Danh sách đăng ký có thể có số người khác nhau giữa các hạng.

## Luồng chia đội

Ban tổ chức nhập danh sách riêng hoặc dùng danh sách người đang tham gia đã lưu trong cơ sở dữ liệu. Tên trong một lượt chia phải duy nhất sau khi bỏ khoảng trắng đầu cuối và bỏ qua khác biệt chữ hoa, chữ thường. Khi dùng danh sách đã lưu, backend đọc lại danh sách tại thời điểm chia và giữ người đã có đội chỉ định ở đúng đội đó.

Thiết lập số đội và quân số mỗi đội theo thể thức giải. Chỉ cho quay khi số người đúng bằng tích hai giá trị. Phiên bản đầu hỗ trợ 2 đến 16 đội, 1 đến 16 người mỗi đội và tối đa 32 người mỗi lượt.

Hạng A, B, C2 và C có lần lượt 4, 3, 3 và 2 điểm. Các đội có quân số bằng nhau. Trong số các cách chia hợp lệ, chọn phương án có chênh lệch điểm giữa đội cao nhất và thấp nhất nhỏ nhất. Vòng quay xáo thứ tự khi tìm phương án, nên các lượt quay có thể cho kết quả khác nhau.

Giao diện dùng lựa chọn “C2 · Chuyền hai” cho vị trí chuyền hai. API nhận cả hạng C2 hoặc vị trí chuyền hai và tính 3 điểm. Nếu cấu hình, danh sách và đội chỉ định không cho phép tìm được phương án hợp lệ, giao diện hiển thị thông báo từ API.

Kết quả đã lưu gồm mã lượt chia, thời điểm tạo, chênh lệch điểm và danh sách các đội. Mỗi đội có số thứ tự, tổng điểm và danh sách người chơi. Liên kết chứa mã lượt chia để mở lại đúng kết quả đã lưu.
