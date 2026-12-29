CREATE TABLE tickets (
    id           BIGSERIAL PRIMARY KEY,
    title        VARCHAR(200)  NOT NULL,
    description  TEXT          NOT NULL,
    status       VARCHAR(20)   NOT NULL,
    priority     VARCHAR(20)   NOT NULL,
    category     VARCHAR(50),
    summary      TEXT,
    created_by   VARCHAR(255)  NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL,
    updated_at   TIMESTAMPTZ   NOT NULL,
    version      BIGINT        NOT NULL DEFAULT 0
);

CREATE INDEX idx_tickets_status ON tickets (status);
CREATE INDEX idx_tickets_priority ON tickets (priority);
CREATE INDEX idx_tickets_created_by ON tickets (created_by);

CREATE TABLE comments (
    id          BIGSERIAL PRIMARY KEY,
    ticket_id   BIGINT        NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    author      VARCHAR(255)  NOT NULL,
    body        TEXT          NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_comments_ticket_id ON comments (ticket_id);
