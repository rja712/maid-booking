CREATE TABLE booking (
    id          BIGINT        AUTO_INCREMENT PRIMARY KEY,
    plan_id     BIGINT        NOT NULL,
    start_time  TIMESTAMP     NOT NULL,
    end_time    TIMESTAMP     NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    status      VARCHAR(20)   NOT NULL,
    FOREIGN KEY (plan_id) REFERENCES plan (id)
);
