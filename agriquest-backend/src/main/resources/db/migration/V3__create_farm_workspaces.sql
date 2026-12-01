CREATE TABLE farm_workspaces (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    state_json TEXT NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
