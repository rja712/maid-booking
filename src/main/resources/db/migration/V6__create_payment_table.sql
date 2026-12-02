CREATE TABLE payment (
    id                BIGINT        AUTO_INCREMENT PRIMARY KEY,
    booking_plan_id   BIGINT        NOT NULL,
    booking_visit_id  BIGINT        NOT NULL,
    method            VARCHAR(20)   NOT NULL,
    amount            DECIMAL(10,2) NOT NULL,
    status            VARCHAR(20)   NOT NULL,
    created_at        TIMESTAMP     NOT NULL,
    FOREIGN KEY (booking_plan_id) REFERENCES booking_plan (id),
    FOREIGN KEY (booking_visit_id) REFERENCES booking_visit (id)
);
