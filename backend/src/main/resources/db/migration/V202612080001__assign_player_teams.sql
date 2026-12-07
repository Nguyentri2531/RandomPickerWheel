UPDATE players AS player
SET fixed_team_number = assignment.team_number
FROM (VALUES
    ('Thành', 5),
    ('Âu', 1),
    ('Thành Trung', 3),
    ('Nam Phùng', 3),
    ('Búi', 2),
    ('Trương tổng', 4),
    ('Bin', 5),
    ('Trường', 6),
    ('Thương', 2),
    ('Nôm', 1),
    ('Trí', 1),
    ('An', 1),
    ('Thiện Lee', 4),
    ('Hòa', 3),
    ('Nông', 3),
    ('Phun cát', 2),
    ('Phước', 6),
    ('Thiên', 5),
    ('Nhật Nam', 4),
    ('Chỉnh', 5),
    ('Giang', 2),
    ('Phúc', 6),
    ('Tùng', 4),
    ('Sủ', 6)
) AS assignment(name, team_number)
WHERE player.name = assignment.name;
