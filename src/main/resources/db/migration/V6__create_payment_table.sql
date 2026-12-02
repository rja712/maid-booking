CREATE TABLE payment (
    id                 BIGINT        AUTO_INCREMENT PRIMARY KEY,
    booking_plan_id    BIGINT        NOT NULL,
    method             VARCHAR(20)   NOT NULL,
    amount             DECIMAL(10,2) NOT NULL,
    status             VARCHAR(20)   NOT NULL,
    idempotency_key    VARCHAR(100)  NOT NULL UNIQUE,
    gateway_reference  VARCHAR(100)  NOT NULL,
    created_at         TIMESTAMP     NOT NULL,
    FOREIGN KEY (booking_plan_id) REFERENCES booking_plan (id)
);

ALTER TABLE booking_visit ADD FOREIGN KEY (payment_id) REFERENCES payment (id);
