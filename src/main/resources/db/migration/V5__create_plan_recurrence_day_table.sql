CREATE TABLE plan_recurrence_day (
    plan_id      VARCHAR(36) NOT NULL,
    day_of_week  VARCHAR(10) NOT NULL,
    PRIMARY KEY (plan_id, day_of_week),
    FOREIGN KEY (plan_id) REFERENCES plan (id)
);
