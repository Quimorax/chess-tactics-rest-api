INSERT INTO puzzles (fen, solution_uci, difficulty, category)
VALUES
    ('7k/8/5KQ1/8/8/8/8/8 w - - 0 1', 'g6g7', 'EASY', 'MATE_IN_ONE'),
    ('6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1', 'a1a8', 'EASY', 'BACK_RANK_MATE'),
    ('3q3k/8/8/4N3/8/8/8/6K1 w - - 0 1', 'e5f7', 'MEDIUM', 'KNIGHT_FORK'),
    ('r5k1/5ppp/8/8/8/8/4RPPP/4R1K1 w - - 0 1', 'e2e8 a8e8 e1e8', 'MEDIUM', 'MATE_IN_TWO')
ON CONFLICT DO NOTHING;
