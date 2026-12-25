-- Create a table for official NBA game highlights
CREATE TABLE game_highlights (
                                 game_id BIGINT PRIMARY KEY,
                                 youtube_video_id VARCHAR(11) NOT NULL UNIQUE,
                                 extended BOOLEAN NOT NULL,
                                 last_verified_at TIMESTAMPTZ NOT NULL,

                                 CONSTRAINT fk_game_highlights_game
                                     FOREIGN KEY (game_id)
                                         REFERENCES games(id)
                                         ON DELETE CASCADE
);