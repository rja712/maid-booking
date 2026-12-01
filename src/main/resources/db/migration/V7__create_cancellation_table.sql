CREATE TABLE cancellation (
    id             BIGINT        AUTO_INCREMENT PRIMARY KEY,
    plan_id        BIGINT        NOT NULL,
    booking_id     BIGINT,
    scope          VARCHAR(30)   NOT NULL,
    refund_amount  DECIMAL(10,2) NOT NULL,
    reason         VARCHAR(255),
    cancelled_at   TIMESTAMP     NOT NULL,
    FOREIGN KEY (plan_id) REFERENCES plan (id),
    FOREIGN KEY (booking_id) REFERENCES booking (id)
);
