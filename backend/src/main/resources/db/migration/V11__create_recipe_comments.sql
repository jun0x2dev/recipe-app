-- 후기, 댓글, 질문을 한 흐름으로 저장한다. 후기만 별점이 있다.
CREATE TABLE recipe_comments (
    id         BIGSERIAL    PRIMARY KEY,
    recipe_id  BIGINT       NOT NULL REFERENCES recipes (id),
    user_id    BIGINT       NOT NULL REFERENCES users (id),
    type       VARCHAR(10)  NOT NULL,
    rating     INTEGER      CHECK (rating BETWEEN 1 AND 5),
    content    VARCHAR(500) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_recipe_comments_recipe ON recipe_comments (recipe_id, created_at);
CREATE UNIQUE INDEX uk_recipe_comments_one_review ON recipe_comments (recipe_id, user_id) WHERE type = 'REVIEW';

CREATE TABLE comment_reports (
    id          BIGSERIAL   PRIMARY KEY,
    reporter_id BIGINT      NOT NULL REFERENCES users (id),
    comment_id  BIGINT      NOT NULL REFERENCES recipe_comments (id),
    reason      VARCHAR(30) NOT NULL,
    created_at  TIMESTAMP   NOT NULL DEFAULT NOW(),
    UNIQUE (reporter_id, comment_id)
);
