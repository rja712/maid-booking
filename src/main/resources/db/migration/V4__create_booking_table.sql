CREATE TABLE booking (
    id                      VARCHAR(36) PRIMARY KEY,
    customer_id             VARCHAR(36) NOT NULL,
    maid_id                 VARCHAR(36) NOT NULL,
    service_type            VARCHAR(30) NOT NULL,
    booking_type            VARCHAR(20) NOT NULL,
    status                  VARCHAR(20) NOT NULL,
    recurrence_time_of_day  TIME,
    recurrence_start_date   DATE,
    recurrence_end_date     DATE,
    created_at              TIMESTAMP   NOT NULL,
    FOREIGN KEY (maid_id) REFERENCES maid (id)
);
