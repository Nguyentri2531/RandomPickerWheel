# Chia đội thể thao

## Luật xếp đội trong README

- Tổng chiến lực của mỗi đội tối đa 14 điểm.
- Mỗi đội phải có ít nhất một người hạng A hoặc S. Đội chỉ gồm người hạng B không đáp ứng yêu cầu này.
- Thang chiến lực được nêu trong README là S = 5, A = 4, B = 3 và C = 2. Người chơi ở vị trí chuyền hai luôn được tính hạng B.
- Danh sách đăng ký có thể có số người khác nhau giữa các hạng.

README chưa nêu cách xử lý hạng D theo luật mới hoặc cách phản hồi khi danh sách không có cách chia thỏa mọi điều kiện. Cần chốt hai điểm này khi cập nhật hành vi.

## Luồng và hành vi hiện tại

Ban tổ chức nhập danh sách người chơi và hạng S, A, B, C hoặc D. Hai người có thể cùng tên. Danh sách giữ từng lượt đăng ký riêng.

Thiết lập số đội và quân số mỗi đội theo thể thức giải. Chỉ cho quay khi số người đúng bằng tích hai giá trị. Phiên bản đầu hỗ trợ 2 đến 16 đội, 1 đến 16 người mỗi đội và tối đa 32 người mỗi lượt.

Hạng S, A, B, C và D có lần lượt 5, 4, 3, 2 và 1 điểm. Các đội có quân số bằng nhau. Trong số các cách chia hợp lệ, chọn phương án có chênh lệch điểm giữa đội cao nhất và thấp nhất nhỏ nhất. Vòng quay xáo thứ tự khi tìm phương án, nên các lượt quay có thể cho kết quả khác nhau.

Phiên bản hiện tại chưa nhận vị trí người chơi, chưa giới hạn 14 điểm và chưa bắt buộc mỗi đội có người hạng A hoặc S.

Kết quả gồm tên, hạng, tổng điểm từng đội và độ chênh lệch. Kết quả mở lại được qua liên kết. Ai có liên kết đều có thể xem danh sách trong lượt chia đó.
