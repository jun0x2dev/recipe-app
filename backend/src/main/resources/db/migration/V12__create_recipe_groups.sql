-- 함께 보는 레시피함. 방장 없이, 나가면 담은 것이 빠지고 마지막 사람이 나가면 사라진다.
CREATE TABLE recipe_groups (
    id          BIGSERIAL   PRIMARY KEY,
    name        VARCHAR(30) NOT NULL,
    invite_code VARCHAR(8)  NOT NULL UNIQUE
);

CREATE TABLE recipe_group_members (
    id        BIGSERIAL PRIMARY KEY,
    group_id  BIGINT    NOT NULL REFERENCES recipe_groups (id),
    user_id   BIGINT    NOT NULL REFERENCES users (id),
    UNIQUE (group_id, user_id)
);

CREATE TABLE recipe_group_recipes (
    id         BIGSERIAL PRIMARY KEY,
    group_id   BIGINT    NOT NULL REFERENCES recipe_groups (id),
    recipe_id  BIGINT    NOT NULL REFERENCES recipes (id),
    added_by   BIGINT    NOT NULL REFERENCES users (id),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (group_id, recipe_id)
);

CREATE INDEX idx_recipe_group_members_user ON recipe_group_members (user_id);
CREATE INDEX idx_recipe_group_recipes_recipe ON recipe_group_recipes (recipe_id);
