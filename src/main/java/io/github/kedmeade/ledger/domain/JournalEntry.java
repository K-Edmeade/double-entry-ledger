package io.github.kedmeade.ledger.domain;

import io.github.kedmeade.ledger.exception.InvalidJournalEntryException;
import io.github.kedmeade.ledger.exception.UnbalancedJournalEntryException;
import java.util.Currency;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record JournalEntry(JournalId id, String description, List<Posting> postings) {

    public JournalEntry {
        Objects.requireNonNull(id, "Journal entry id cannot be null");
        Objects.requireNonNull(description, "Journal entry description cannot be null");
        if (description.isBlank()) {
            throw new IllegalArgumentException("Journal entry description cannot be blank");
        }
        Objects.requireNonNull(postings, "Journal entry postings cannot be null");

        postings = List.copyOf(postings);

        if (postings.size() < 2) {
            throw new InvalidJournalEntryException("Journal entry must have at least two postings");
        }

        requireUniqueAccounts(postings);

        Currency currency = postings.getFirst().amount().currency();

        Money debit = total(postings, Side.DEBIT, currency);
        Money credit = total(postings, Side.CREDIT, currency);

        if (!debit.equals(credit)) {
            throw new UnbalancedJournalEntryException(debit, credit);
        }
    }

    private static Money total(List<Posting> postings, Side side, Currency currency) {
        Money total = new Money(0, currency);
        for (Posting posting : postings) {
            if (posting.side() == side) {
                total = total.add(posting.amount());
            }
        }
        return total;
    }

    private static void requireUniqueAccounts(List<Posting> postings) {
        Set<AccountId> accountIds = new HashSet<>();
        for (Posting posting : postings) {
            if (!accountIds.add(posting.accountId())) {
                throw new InvalidJournalEntryException("Journal entry must have unique accounts");
            }
        }
    }
}
