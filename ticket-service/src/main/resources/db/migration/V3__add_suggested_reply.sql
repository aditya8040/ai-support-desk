ALTER TABLE tickets ADD COLUMN suggested_reply TEXT;
ALTER TABLE tickets ADD COLUMN suggestion_sources TEXT[] NOT NULL DEFAULT '{}';
