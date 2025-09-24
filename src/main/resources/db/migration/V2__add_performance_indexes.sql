-- Performance indexes for frequent queries
CREATE INDEX IF NOT EXISTS idx_flix_imdb_id ON flix(imdb_id);
CREATE INDEX IF NOT EXISTS idx_flix_name ON flix(name);
CREATE INDEX IF NOT EXISTS idx_flix_year ON flix(year);
CREATE INDEX IF NOT EXISTS idx_flix_name_year ON flix(name, year);
CREATE INDEX IF NOT EXISTS idx_flix_deleted ON flix(deleted);

CREATE INDEX IF NOT EXISTS idx_cast_member_imdb_id ON cast_member(imdb_id);
CREATE INDEX IF NOT EXISTS idx_cast_member_name ON cast_member(name);
CREATE INDEX IF NOT EXISTS idx_cast_member_favourite ON cast_member(favourite);

CREATE INDEX IF NOT EXISTS idx_tag_name ON tag(name);
CREATE INDEX IF NOT EXISTS idx_tag_favourite ON tag(favourite);

CREATE INDEX IF NOT EXISTS idx_relevancy_first_id ON relevancy(first_id);
CREATE INDEX IF NOT EXISTS idx_relevancy_score ON relevancy(score DESC);

-- Full-text search index
CREATE INDEX IF NOT EXISTS idx_flix_fulltext ON flix USING gin (to_tsvector('english', name || ' ' || coalesce(description,'')));
