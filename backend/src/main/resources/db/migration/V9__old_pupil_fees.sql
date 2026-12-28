CREATE TABLE class_old_fee (
    school_class_id BIGINT PRIMARY KEY,
    amount DECIMAL(12,2) NOT NULL
);
ALTER TABLE enrollment ADD COLUMN is_old BOOLEAN NOT NULL DEFAULT FALSE;
