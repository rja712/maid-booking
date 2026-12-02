CREATE TABLE refund (
    id                BIGINT        AUTO_INCREMENT PRIMARY KEY,
    booking_plan_id   BIGINT        NOT NULL,
    booking_visit_id  BIGINT        NOT NULL UNIQUE,
    payment_id        BIGINT,
    amount            DECIMAL(10,2) NOT NULL,
    status            VARCHAR(25)   NOT NULL,
    created_at        TIMESTAMP     NOT NULL,
    FOREIGN KEY (booking_plan_id) REFERENCES booking_plan (id),
    FOREIGN KEY (booking_visit_id) REFERENCES booking_visit (id),
    FOREIGN KEY (payment_id) REFERENCES payment (id)
);
