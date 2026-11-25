package io.github.kedmeade.ledger.domain;

import java.util.Objects;

public record Posting(AccountId accountId, Side side, Money amount) {

    public Posting {
        Objects.requireNonNull(accountId, "Account ID cannot be null");
        Objects.requireNonNull(side, "Posting side cannot be null");
        Objects.requireNonNull(amount, "Posting amount cannot be null");
        if (amount.amountMinor() <= 0) {
            throw new IllegalArgumentException("Posting amount must be greater than zero");
        }
    }

    public static Posting debit(AccountId accountId, Money amount) {
        return new Posting(accountId, Side.DEBIT, amount);
    }

    public static Posting credit(AccountId accountId, Money amount) {
        return new Posting(accountId, Side.CREDIT, amount);
    }
}
