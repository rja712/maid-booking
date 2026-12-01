CREATE TABLE maid_availability_window (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    maid_id      VARCHAR(36) NOT NULL,
    day_of_week  VARCHAR(10) NOT NULL,
    start_time   TIME        NOT NULL,
    end_time     TIME        NOT NULL,
    FOREIGN KEY (maid_id) REFERENCES maid (id)
);
