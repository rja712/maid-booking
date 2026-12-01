CREATE TABLE maid (
    id              BIGINT        AUTO_INCREMENT PRIMARY KEY,
    government_id   VARCHAR(12)   NOT NULL UNIQUE,
    name            VARCHAR(100)  NOT NULL,
    gender          VARCHAR(20)   NOT NULL,
    locality        VARCHAR(100)  NOT NULL,
    price_per_hour  DECIMAL(10,2) NOT NULL,
    rating          DOUBLE        NOT NULL DEFAULT 0
);
