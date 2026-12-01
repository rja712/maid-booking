CREATE TABLE payment (
    id             VARCHAR(36)   PRIMARY KEY,
    booking_id     VARCHAR(36)   NOT NULL,
    occurrence_id  VARCHAR(36)   NOT NULL,
    method         VARCHAR(20)   NOT NULL,
    amount         DECIMAL(10,2) NOT NULL,
    status         VARCHAR(20)   NOT NULL,
    created_at     TIMESTAMP     NOT NULL,
    FOREIGN KEY (booking_id) REFERENCES booking (id),
    FOREIGN KEY (occurrence_id) REFERENCES booking_occurrence (id)
);
