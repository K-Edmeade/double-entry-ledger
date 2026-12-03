package io.github.kedmeade.ledger.eventstore;

import io.github.kedmeade.ledger.exception.StreamVersionConflictException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class EventStore {

    private final JdbcClient jdbcClient;

    public EventStore(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /**
     * Appends events to a stream, only if the stream is still at {@code expectedVersion}. A new stream is at version 0.
     * Events are numbered from {@code expectedVersion + 1}.
     */
    @Transactional
    public void append(UUID streamId, long expectedVersion, List<NewEvent> events) {
        Objects.requireNonNull(streamId, "Stream ID cannot be null");
        Objects.requireNonNull(events, "Events cannot be null");
        if (expectedVersion < 0) {
            throw new IllegalArgumentException("Expected version cannot be negative");
        }
        if (events.isEmpty()) {
            throw new IllegalArgumentException("Events cannot be empty");
        }

        long version = expectedVersion;
        try {
            for (NewEvent event : events) {
                version = Math.addExact(version, 1);
                jdbcClient
                        .sql("""
                                INSERT INTO events (stream_id, version, event_type, payload)
                                VALUES (:streamId, :version, :type, CAST(:payload AS JSONB))
                                """)
                        .param("streamId", streamId)
                        .param("version", version)
                        .param("type", event.type())
                        .param("payload", event.payload())
                        .update();
            }
        } catch (DuplicateKeyException e) {
            throw new StreamVersionConflictException(streamId, expectedVersion, e);
        }
    }

    public List<StoredEvent> read(UUID streamId) {
        Objects.requireNonNull(streamId, "Stream ID cannot be null");

        return jdbcClient
                .sql("""
                        SELECT stream_id, version, event_type, payload, recorded_at
                        FROM events
                        WHERE stream_id = :streamId
                        ORDER BY version
                        """)
                .param("streamId", streamId)
                .query((rs, rowNum) -> new StoredEvent(
                        rs.getObject("stream_id", UUID.class),
                        rs.getLong("version"),
                        rs.getString("event_type"),
                        rs.getString("payload"),
                        rs.getObject("recorded_at", OffsetDateTime.class).toInstant()))
                .list();
    }
}
