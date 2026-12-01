CREATE TABLE payment (
    id          VARCHAR(36)   PRIMARY KEY,
    plan_id     VARCHAR(36)   NOT NULL,
    booking_id  VARCHAR(36)   NOT NULL,
    method      VARCHAR(20)   NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    status      VARCHAR(20)   NOT NULL,
    created_at  TIMESTAMP     NOT NULL,
    FOREIGN KEY (plan_id) REFERENCES plan (id),
    FOREIGN KEY (booking_id) REFERENCES booking (id)
);
