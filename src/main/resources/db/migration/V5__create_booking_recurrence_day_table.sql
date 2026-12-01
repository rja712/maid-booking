CREATE TABLE booking_recurrence_day (
    booking_id   VARCHAR(36) NOT NULL,
    day_of_week  VARCHAR(10) NOT NULL,
    PRIMARY KEY (booking_id, day_of_week),
    FOREIGN KEY (booking_id) REFERENCES booking (id)
);
