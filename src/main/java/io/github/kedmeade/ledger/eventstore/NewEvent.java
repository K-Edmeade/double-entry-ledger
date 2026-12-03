package io.github.kedmeade.ledger.eventstore;

import java.util.Objects;

public record NewEvent(String type, String payload) {

    public NewEvent {
        Objects.requireNonNull(type, "Event type cannot be null");
        if (type.isBlank()) {
            throw new IllegalArgumentException("Event type cannot be blank");
        }
        Objects.requireNonNull(payload, "Event payload cannot be null");
        if (payload.isBlank()) {
            throw new IllegalArgumentException("Event payload cannot be blank");
        }
    }
}
