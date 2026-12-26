-- Run once from the repository root using a MySQL 8.0.18+ administrator.
-- Save the generated account password privately for DB_PASSWORD.
CREATE DATABASE journal CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE journal;
SOURCE backend/src/main/resources/schema.sql
CREATE USER 'journal'@'127.0.0.1' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT, INSERT, UPDATE, DELETE ON journal.essays TO 'journal'@'127.0.0.1';
GRANT SELECT, INSERT, DELETE ON journal.site_background TO 'journal'@'127.0.0.1';
GRANT SELECT, INSERT, UPDATE, DELETE ON journal.moments TO 'journal'@'127.0.0.1';
GRANT SELECT (id, essay_id, moment_id, nickname, body, created_at), INSERT, DELETE
    ON journal.comments TO 'journal'@'127.0.0.1';
