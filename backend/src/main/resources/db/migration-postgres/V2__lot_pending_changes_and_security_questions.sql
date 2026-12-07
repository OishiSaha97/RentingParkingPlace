ALTER TABLE parking_lots
    ADD COLUMN has_pending_changes BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN pending_changes_json TEXT NULL;

ALTER TABLE users
    ADD COLUMN reset_failed_attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN reset_window_start TIMESTAMPTZ NULL,
    ADD COLUMN reset_locked_until TIMESTAMPTZ NULL;

CREATE TABLE user_security_questions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    question_text VARCHAR(255) NOT NULL,
    answer_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sec_q_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE password_reset_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_password_reset_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
