CREATE TABLE maid_service_type (
    maid_id       VARCHAR(36) NOT NULL,
    service_type  VARCHAR(30) NOT NULL,
    PRIMARY KEY (maid_id, service_type),
    FOREIGN KEY (maid_id) REFERENCES maid (id)
);
