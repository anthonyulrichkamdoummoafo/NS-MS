CREATE TABLE monthly_report (
    report_month CHAR(7) PRIMARY KEY,
    ready_at DATETIME(6) NOT NULL
);
CREATE TABLE notification_read (
    username VARCHAR(100) NOT NULL,
    item_key VARCHAR(100) NOT NULL,
    PRIMARY KEY (username, item_key)
);
