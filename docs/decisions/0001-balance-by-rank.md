# Cân bằng theo tổng điểm hạng

Quyết định này mô tả thuật toán đang dùng. [Luật xếp đội trong README](../srs/team-draw.md#luật-xếp-đội-trong-readme) bổ sung điều kiện về tổng điểm, hạng tối thiểu trong đội và vị trí chuyền hai. Thuật toán hiện tại chưa áp dụng các điều kiện đó.

Tổng điểm người chơi xác định mức trung bình của mỗi đội. Backend xét các khoảng điểm có thể chứa mức trung bình, từ ngắn đến dài. Trong mỗi khoảng, hệ thống thử các tổ hợp quân số theo hạng và ghi nhớ các trạng thái đã xét. Khoảng đầu tiên chia được toàn bộ người chơi cho biết chênh lệch tối thiểu.

Thứ tự xét tổ hợp, thứ tự người cùng hạng và thứ tự đội được xáo trước khi gán kết quả. Các cách chia hợp lệ có thể có xác suất khác nhau.

PostgreSQL lưu ảnh chụp kết quả theo từng lượt quay. Các lần mở lại lấy đúng kết quả đã lưu.
