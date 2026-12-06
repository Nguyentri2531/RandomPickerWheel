CREATE TABLE players (
    id SERIAL PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    rank VARCHAR(2) NOT NULL CHECK (rank IN ('A', 'B', 'C', 'C2')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    fixed_team_number INT NULL CHECK (fixed_team_number >= 1)
);