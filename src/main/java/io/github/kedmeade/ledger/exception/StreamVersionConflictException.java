package io.github.kedmeade.ledger.exception;

import java.util.UUID;

public class StreamVersionConflictException extends RuntimeException {

    private static final String MESSAGE = "Stream %s is no longer at expected version %d";

    public StreamVersionConflictException(UUID streamId, long expectedVersion, Throwable cause) {
        super(MESSAGE.formatted(streamId, expectedVersion), cause);
    }
}
