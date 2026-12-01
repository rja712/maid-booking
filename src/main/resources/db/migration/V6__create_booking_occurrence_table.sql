CREATE TABLE booking_occurrence (
    id          VARCHAR(36)   PRIMARY KEY,
    booking_id  VARCHAR(36)   NOT NULL,
    start_time  TIMESTAMP     NOT NULL,
    end_time    TIMESTAMP     NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    status      VARCHAR(20)   NOT NULL,
    FOREIGN KEY (booking_id) REFERENCES booking (id)
);
