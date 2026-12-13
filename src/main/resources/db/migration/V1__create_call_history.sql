CREATE TABLE call_history (
    id          BIGSERIAL PRIMARY KEY,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    http_method VARCHAR(10)              NOT NULL,
    endpoint    VARCHAR(255)             NOT NULL,
    parameters  TEXT,
    status_code INTEGER                  NOT NULL,
    response    TEXT,
    error       TEXT
);

CREATE INDEX idx_call_history_created_at ON call_history (created_at DESC);
