package io.github.kedmeade.ledger.domain;

import io.github.kedmeade.ledger.exception.CurrencyMismatchException;
import java.util.Currency;
import java.util.Objects;

/** A ledger account. The balance is signed: debits minus credits. */
public record Account(AccountId id, String name, AccountType type, Currency currency, Money balance) {

    public Account {
        Objects.requireNonNull(id, "Account ID cannot be null");
        Objects.requireNonNull(name, "Account name cannot be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Account name cannot be blank");
        }
        Objects.requireNonNull(type, "Account type cannot be null");
        Objects.requireNonNull(currency, "Account currency cannot be null");
        Objects.requireNonNull(balance, "Account balance cannot be null");
        if (!balance.currency().equals(currency)) {
            throw new CurrencyMismatchException(currency, balance.currency());
        }
    }

    /** Opens a new account at a zero balance. Money only ever arrives through postings. */
    public static Account open(AccountId id, String name, AccountType type, Currency currency) {
        Objects.requireNonNull(currency, "Account currency cannot be null");
        return new Account(id, name, type, currency, new Money(0, currency));
    }

    public Account apply(Posting posting) {

        Objects.requireNonNull(posting, "Posting cannot be null");
        if (!posting.accountId().equals(id())) {
            throw new IllegalArgumentException("Posting account ID does not match this account ID: " + id().value()
                    + " vs " + posting.accountId().value());
        }

        return switch (posting.side()) {
            case DEBIT ->
                new Account(id(), name(), type(), currency(), balance().add(posting.amount()));
            case CREDIT ->
                new Account(id(), name(), type(), currency(), balance().subtract(posting.amount()));
        };
    }
}
