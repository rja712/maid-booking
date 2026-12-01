CREATE TABLE cancellation (
    id             VARCHAR(36)   PRIMARY KEY,
    plan_id        VARCHAR(36)   NOT NULL,
    booking_id     VARCHAR(36),
    scope          VARCHAR(30)   NOT NULL,
    refund_amount  DECIMAL(10,2) NOT NULL,
    reason         VARCHAR(255),
    cancelled_at   TIMESTAMP     NOT NULL,
    FOREIGN KEY (plan_id) REFERENCES plan (id),
    FOREIGN KEY (booking_id) REFERENCES booking (id)
);
