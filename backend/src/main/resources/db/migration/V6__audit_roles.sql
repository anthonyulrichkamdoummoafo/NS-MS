-- Expanded role catalogue for school operations
INSERT IGNORE INTO role (code, name) VALUES
    ('TEACHER', 'Teacher'),
    ('ACCOUNTANT', 'Accountant'),
    ('VIEWER', 'Read-only viewer');

CREATE TABLE user_audit_log (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(64)  NOT NULL,
    action      VARCHAR(64)  NOT NULL,
    summary     VARCHAR(255) NOT NULL,
    http_method VARCHAR(12)  NOT NULL,
    path        VARCHAR(255) NOT NULL,
    created_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_user_audit_username_created (username, created_at)
);
