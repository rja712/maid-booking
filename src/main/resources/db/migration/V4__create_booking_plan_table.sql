CREATE TABLE booking_plan (
    id               BIGINT       AUTO_INCREMENT PRIMARY KEY,
    customer_id      VARCHAR(36)  NOT NULL,
    maid_id          BIGINT       NOT NULL,
    service_type     VARCHAR(30)  NOT NULL,
    booking_type     VARCHAR(20)  NOT NULL,
    status           VARCHAR(20)  NOT NULL,
    cron_expression  VARCHAR(100) NOT NULL,
    start_date       DATE         NOT NULL,
    end_date         DATE         NOT NULL,
    created_at       TIMESTAMP    NOT NULL,
    hold_expires_at  TIMESTAMP    NOT NULL,
    FOREIGN KEY (maid_id) REFERENCES maid (id)
);
