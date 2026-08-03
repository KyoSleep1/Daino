CREATE TABLE IF NOT EXISTS password_recovery_request
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    user_id
    BIGINT
    NOT
    NULL,
    verification_code
    VARCHAR
(
    10
) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP NULL,
    CONSTRAINT fk_password_recovery_user FOREIGN KEY
(
    user_id
) REFERENCES app_user
(
    id
) ON DELETE CASCADE,
    INDEX ix_password_recovery_user_created
(
    user_id,
    created_at
)
    );
