package io.github.kedmeade.ledger.eventstore;

import java.time.Instant;
import java.util.UUID;

public record StoredEvent(UUID streamId, long version, String type, String payload, Instant recordedAt) {}
