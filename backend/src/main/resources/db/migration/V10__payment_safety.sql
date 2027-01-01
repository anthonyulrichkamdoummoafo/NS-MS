ALTER TABLE payment
    ADD COLUMN request_key VARCHAR(64) NULL,
    ADD COLUMN cancelled_at TIMESTAMP(6) NULL DEFAULT NULL,
    ADD COLUMN cancelled_by VARCHAR(100) NULL,
    ADD COLUMN cancel_reason VARCHAR(255) NULL;
ALTER TABLE payment ADD CONSTRAINT uk_payment_request_key UNIQUE (request_key);
