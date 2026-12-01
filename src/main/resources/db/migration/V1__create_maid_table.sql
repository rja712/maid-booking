CREATE TABLE maid (
    id              VARCHAR(36)   PRIMARY KEY,
    name            VARCHAR(100)  NOT NULL,
    gender          VARCHAR(20)   NOT NULL,
    locality        VARCHAR(100)  NOT NULL,
    price_per_hour  DECIMAL(10,2) NOT NULL,
    rating          DOUBLE        NOT NULL DEFAULT 0
);
