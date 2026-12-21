-- 관리자 접속 통계용. 마지막 접속 시각만 남긴다.
ALTER TABLE users ADD COLUMN last_active_at TIMESTAMP;

CREATE INDEX idx_users_last_active_at ON users (last_active_at);
