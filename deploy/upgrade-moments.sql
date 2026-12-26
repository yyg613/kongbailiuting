-- Only for installations predating moments. Run mysql from the repo root after backup.
USE journal;
SOURCE backend/src/main/resources/schema.sql
ALTER TABLE comments
    ADD COLUMN moment_id BIGINT NULL AFTER essay_id,
    ADD INDEX idx_moment (moment_id, id),
    ADD CONSTRAINT fk_moment FOREIGN KEY (moment_id) REFERENCES moments(id) ON DELETE CASCADE;
GRANT SELECT, INSERT, UPDATE, DELETE ON journal.moments TO 'journal'@'127.0.0.1';
GRANT SELECT (moment_id) ON journal.comments TO 'journal'@'127.0.0.1';
