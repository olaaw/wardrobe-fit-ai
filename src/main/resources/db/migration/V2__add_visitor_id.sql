ALTER TABLE wardrobe_items ADD COLUMN visitor_id VARCHAR(64) NOT NULL DEFAULT 'default';
CREATE INDEX idx_wardrobe_visitor ON wardrobe_items(visitor_id);

ALTER TABLE recommendation_history ADD COLUMN visitor_id VARCHAR(64) NOT NULL DEFAULT 'default';
CREATE INDEX idx_history_visitor ON recommendation_history(visitor_id);

ALTER TABLE user_profile ADD COLUMN visitor_id VARCHAR(64) NOT NULL DEFAULT 'default';
CREATE UNIQUE INDEX idx_profile_visitor ON user_profile(visitor_id);
