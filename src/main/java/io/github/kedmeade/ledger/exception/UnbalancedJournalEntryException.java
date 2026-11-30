package io.github.kedmeade.ledger.exception;

import io.github.kedmeade.ledger.domain.Money;

public class UnbalancedJournalEntryException extends IllegalArgumentException {

    public UnbalancedJournalEntryException(Money debits, Money credits) {
        super("Journal entry does not balance: debits %d, credits %d (%s)"
                .formatted(debits.amountMinor(), credits.amountMinor(), debits.currency()));
    }
}
