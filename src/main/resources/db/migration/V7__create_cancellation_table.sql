CREATE TABLE cancellation (
    id                BIGINT        AUTO_INCREMENT PRIMARY KEY,
    booking_plan_id   BIGINT        NOT NULL,
    booking_visit_id  BIGINT,
    scope             VARCHAR(30)   NOT NULL,
    refund_amount     DECIMAL(10,2) NOT NULL,
    reason            VARCHAR(255),
    cancelled_at      TIMESTAMP     NOT NULL,
    FOREIGN KEY (booking_plan_id) REFERENCES booking_plan (id),
    FOREIGN KEY (booking_visit_id) REFERENCES booking_visit (id)
);
