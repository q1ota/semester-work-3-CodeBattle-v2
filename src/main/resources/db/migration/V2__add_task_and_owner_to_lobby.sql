ALTER TABLE lobbies ADD COLUMN task_id    BIGINT REFERENCES tasks(id);
ALTER TABLE lobbies ADD COLUMN created_by BIGINT REFERENCES users(id);
