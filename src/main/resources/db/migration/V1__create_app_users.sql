CREATE TABLE IF NOT EXISTS app_users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(120) NOT NULL,
    roles VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO app_users (username, password_hash, roles, enabled)
VALUES (
    'admin',
    '$2y$12$bchGbqG9q3U1M2Xs0SDqreH4vqaRG9bC0d3oTFuW0DkfHC3FAYRkS',
    'ROLE_USER',
    TRUE
)
ON CONFLICT (username) DO NOTHING;
