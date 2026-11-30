package io.github.kedmeade.ledger.exception;

public class InvalidJournalEntryException extends IllegalArgumentException {

    public InvalidJournalEntryException(String message) {
        super(message);
    }
}
