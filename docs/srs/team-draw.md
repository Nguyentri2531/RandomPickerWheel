# Chia đội thể thao

## Luật xếp đội trong README

- Tổng chiến lực của mỗi đội tối đa 12 điểm.
- Mỗi đội phải có ít nhất một người hạng A. Đội chỉ gồm cầu thủ hạng B trở xuống không đáp ứng yêu cầu này.
- Thang chiến lực được nêu trong README là A = 4, B = 3, C2 = 3 và C = 2. Người chơi ở vị trí chuyền hai được xếp là C2.
- Danh sách đăng ký có thể có số người khác nhau giữa các hạng.

## Chọn người và công bố đội hình

Trang mở ở chế độ chọn người tự do. Người dùng nhập tên và hạng, rồi quay từ danh sách. Popup hiện tên của người được chọn. Xác nhận sẽ đưa người đó khỏi vòng quay. Hủy sẽ giữ người đó trong danh sách và cho quay lại. Khi còn người cuối cùng, trang hiển thị người đó và dừng quay.

Biểu tượng con mắt ở cuối trang mở ô nhập mã. Sau khi backend xác nhận mã đúng, trang tải 24 người đang hoạt động, bắt đầu ở Đội 1 và hiện các nút hạng A, B, C2, C. Chọn hạng sẽ lọc tên và số lượng trên cả vòng quay và tab Danh sách.

Backend công bố theo thứ tự hạng A, B, C rồi C2. Trong mỗi hạng, trang tự đi qua các đội có người thuộc hạng đó theo số đội tăng dần. Hạng A và C công bố tối đa một người mỗi đội, phần dư để ban tổ chức xử lý bên ngoài. Hạng B và C2 công bố theo các chỉ định đã lưu. Vòng quay dừng khi hết lượt theo thứ tự này. Tab Kết quả vẫn hiển thị tên đã xác nhận theo thứ tự quay. Các nút hạng và tiến độ đội nằm dưới khu vực vòng quay.

Tải lại trang sẽ mở chế độ chọn người tự do. Nhập lại mã sẽ bắt đầu phiên công bố mới từ Đội 1. Phiên công bố chỉ lưu tiến độ tạm thời và đọc đội hình từ dữ liệu đã gán.

## API chia đội theo cấu hình

API chia đội từ danh sách do người gọi cung cấp hỗ trợ 2 đến 16 đội, 1 đến 16 người mỗi đội và tối đa 32 người mỗi lượt. Số người phải đúng bằng số đội nhân số người mỗi đội. Tên trong một lượt phải duy nhất sau khi bỏ khoảng trắng đầu cuối và bỏ qua khác biệt chữ hoa, chữ thường.

Hạng A, B, C2 và C có lần lượt 4, 3, 3 và 2 điểm. Các đội có quân số bằng nhau. Trong số các cách chia hợp lệ, chọn phương án có chênh lệch điểm giữa đội cao nhất và thấp nhất nhỏ nhất. Vòng quay xáo thứ tự khi tìm phương án, nên các lượt quay có thể cho kết quả khác nhau.

Giao diện dùng lựa chọn “C2 · Chuyền hai” cho vị trí chuyền hai. API nhận cả hạng C2 hoặc vị trí chuyền hai và tính 3 điểm. Nếu cấu hình, danh sách và đội chỉ định không cho phép tìm được phương án hợp lệ, giao diện hiển thị thông báo từ API.

Kết quả đã lưu gồm mã lượt chia, thời điểm tạo, chênh lệch điểm và danh sách các đội. Mỗi đội có số thứ tự, tổng điểm và danh sách người chơi. Liên kết chứa mã lượt chia để mở lại đúng kết quả đã lưu.
