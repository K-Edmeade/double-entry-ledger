package io.github.kedmeade.ledger.domain;

import java.util.Objects;
import java.util.UUID;

public record JournalId(UUID value) {

    public JournalId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static JournalId newId() {
        return new JournalId(UUID.randomUUID());
    }
}
