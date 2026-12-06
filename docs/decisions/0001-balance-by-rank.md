# Cân bằng theo tổng điểm hạng

Backend giữ người đã chỉ định ở đúng đội, rồi tạo các tổ hợp hạng cho số chỗ còn trống. Một tổ hợp chỉ được xét nếu đội đủ quân số, có ít nhất một người hạng A và không vượt 12 điểm.

Tổng điểm người chơi xác định mức trung bình của mỗi đội. Backend xét các khoảng điểm có thể chứa mức trung bình, từ ngắn đến dài. Trong mỗi khoảng, hệ thống thử các tổ hợp quân số theo hạng và ghi nhớ các trạng thái đã xét. Khoảng đầu tiên chia được toàn bộ người chơi cho biết chênh lệch tối thiểu.

Backend xáo thứ tự xét tổ hợp và thứ tự người cùng hạng chưa có đội chỉ định. Số thứ tự đội được giữ theo chỉ định. Các cách chia hợp lệ có thể có xác suất khác nhau.

PostgreSQL lưu ảnh chụp kết quả theo từng lượt quay. Các lần mở lại lấy đúng kết quả đã lưu.
