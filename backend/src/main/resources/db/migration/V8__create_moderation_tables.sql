-- 레시피 신고: 같은 사용자는 같은 레시피를 한 번만 신고할 수 있다.
CREATE TABLE recipe_reports (
    id          BIGSERIAL   PRIMARY KEY,
    reporter_id BIGINT      NOT NULL REFERENCES users (id),
    recipe_id   BIGINT      NOT NULL REFERENCES recipes (id),
    reason      VARCHAR(30) NOT NULL,
    created_at  TIMESTAMP   NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_recipe_reports_reporter_recipe UNIQUE (reporter_id, recipe_id)
);

CREATE INDEX idx_recipe_reports_recipe_id ON recipe_reports (recipe_id);
CREATE INDEX idx_recipe_reports_created_at ON recipe_reports (created_at);

-- 사용자 차단: blocker는 blocked의 레시피를 보지 않는다.
CREATE TABLE user_blocks (
    id         BIGSERIAL PRIMARY KEY,
    blocker_id BIGINT    NOT NULL REFERENCES users (id),
    blocked_id BIGINT    NOT NULL REFERENCES users (id),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_user_blocks_blocker_blocked UNIQUE (blocker_id, blocked_id)
);

CREATE INDEX idx_user_blocks_blocked_id ON user_blocks (blocked_id);
