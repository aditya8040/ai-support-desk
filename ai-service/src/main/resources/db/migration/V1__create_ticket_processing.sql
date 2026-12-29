CREATE TABLE ticket_processing (
    ticket_id    BIGINT       PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    created_by   VARCHAR(255) NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    received_at  TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL
);
