CREATE TABLE payment (
    id          BIGINT        AUTO_INCREMENT PRIMARY KEY,
    plan_id     BIGINT        NOT NULL,
    booking_id  BIGINT        NOT NULL,
    method      VARCHAR(20)   NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    status      VARCHAR(20)   NOT NULL,
    created_at  TIMESTAMP     NOT NULL,
    FOREIGN KEY (plan_id) REFERENCES plan (id),
    FOREIGN KEY (booking_id) REFERENCES booking (id)
);
