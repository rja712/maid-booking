CREATE TABLE booking_visit (
    id               BIGINT        AUTO_INCREMENT PRIMARY KEY,
    booking_plan_id  BIGINT        NOT NULL,
    start_time       TIMESTAMP     NOT NULL,
    end_time         TIMESTAMP     NOT NULL,
    amount           DECIMAL(10,2) NOT NULL,
    status           VARCHAR(20)   NOT NULL,
    payment_id       BIGINT,
    FOREIGN KEY (booking_plan_id) REFERENCES booking_plan (id)
);
