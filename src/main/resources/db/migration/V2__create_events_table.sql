-- Append-only event store (ADR-0002). Each journal entry is its own stream (ADR-0004).
CREATE TABLE events (
    stream_id   UUID        NOT NULL,
    version     BIGINT      NOT NULL CHECK (version > 0),
    event_type  TEXT        NOT NULL,
    payload     JSONB       NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT events_stream_version_unique PRIMARY KEY (stream_id, version)
);
