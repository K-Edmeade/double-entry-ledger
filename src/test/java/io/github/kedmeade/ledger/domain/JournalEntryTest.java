package io.github.kedmeade.ledger.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kedmeade.ledger.exception.CurrencyMismatchException;
import io.github.kedmeade.ledger.exception.InvalidJournalEntryException;
import io.github.kedmeade.ledger.exception.UnbalancedJournalEntryException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;

class JournalEntryTest {

    private static final AccountId CASH = AccountId.newId();
    private static final AccountId SALES = AccountId.newId();
    private static final AccountId VAT_PAYABLE = AccountId.newId();
    private static final Currency GBP = Currency.getInstance("GBP");

    @Test
    void balancedTwoPostingJournalEntryIsValid() {

        JournalId journalId = JournalId.newId();

        JournalEntry journalEntry = new JournalEntry(
                journalId,
                "Sale of goods",
                List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(100, GBP))));

        assertThat(journalEntry.id()).isEqualTo(journalId);
        assertThat(journalEntry.description()).isEqualTo("Sale of goods");
        assertThat(journalEntry.postings()).hasSize(2);
    }

    @Test
    void splitBalancedJournalEntryIsValid() {
        JournalId journalId = JournalId.newId();

        JournalEntry journalEntry = new JournalEntry(
                journalId,
                "Sale of goods with VAT",
                List.of(
                        Posting.debit(CASH, new Money(120, GBP)),
                        Posting.credit(SALES, new Money(100, GBP)),
                        Posting.credit(VAT_PAYABLE, new Money(20, GBP))));

        assertThat(journalEntry.id()).isEqualTo(journalId);
        assertThat(journalEntry.description()).isEqualTo("Sale of goods with VAT");
        assertThat(journalEntry.postings()).hasSize(3);
    }

    @Test
    void unbalancedJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        "Unbalanced entry",
                        List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(90, GBP)))))
                .isInstanceOf(UnbalancedJournalEntryException.class)
                .hasMessageContaining("Journal entry does not balance");
    }

    @Test
    void journalEntryWithAllDebitPostingsIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        "All debit entry",
                        List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.debit(SALES, new Money(100, GBP)))))
                .isInstanceOf(UnbalancedJournalEntryException.class)
                .hasMessageContaining("Journal entry does not balance");
    }

    @Test
    void journalEntryWithAllCreditPostingsIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        "All credit entry",
                        List.of(Posting.credit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(100, GBP)))))
                .isInstanceOf(UnbalancedJournalEntryException.class)
                .hasMessageContaining("Journal entry does not balance");
    }

    @Test
    void singlePostingJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(), "Single posting entry", List.of(Posting.debit(CASH, new Money(100, GBP)))))
                .isInstanceOf(InvalidJournalEntryException.class)
                .hasMessageContaining("Journal entry must have at least two postings");
    }

    @Test
    void emptyPostingsJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(JournalId.newId(), "Empty postings entry", List.of()))
                .isInstanceOf(InvalidJournalEntryException.class)
                .hasMessageContaining("Journal entry must have at least two postings");
    }

    @Test
    void nullPostingsJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(JournalId.newId(), "null postings", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Journal entry postings cannot be null");
    }

    @Test
    void nullDescriptionJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        null,
                        List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(100, GBP)))))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Journal entry description cannot be null");
    }

    @Test
    void emptyDescriptionJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        "",
                        List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(100, GBP)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Journal entry description cannot be blank");
    }

    @Test
    void blankDescriptionJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        "   ",
                        List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(100, GBP)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Journal entry description cannot be blank");
    }

    @Test
    void nullJournalIdJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        null,
                        "Null journal ID entry",
                        List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(100, GBP)))))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Journal entry id cannot be null");
    }

    @Test
    void mismatchedCurrenciesJournalEntryIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        "Mismatched currencies entry",
                        List.of(
                                Posting.debit(CASH, new Money(100, GBP)),
                                Posting.credit(SALES, new Money(100, Currency.getInstance("USD"))))))
                .isInstanceOf(CurrencyMismatchException.class)
                .hasMessageContaining("Cannot operate on Money with different currencies");
    }

    @Test
    void bothEntriesToSameAccountIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        "Both entries to same account",
                        List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(CASH, new Money(100, GBP)))))
                .isInstanceOf(InvalidJournalEntryException.class)
                .hasMessageContaining("Journal entry must have unique accounts");
    }

    @Test
    void multipleEntriesToSameAccountWithDifferentAmountsIsInvalid() {

        assertThatThrownBy(() -> new JournalEntry(
                        JournalId.newId(),
                        "Multiple entries to same account with different amounts",
                        List.of(
                                Posting.debit(CASH, new Money(50, GBP)),
                                Posting.debit(CASH, new Money(50, GBP)),
                                Posting.credit(SALES, new Money(100, GBP)))))
                .isInstanceOf(InvalidJournalEntryException.class)
                .hasMessageContaining("Journal entry must have unique accounts");
    }

    @Test
    void modifyingTheOriginalPostingsListDoesNotAffectTheJournalEntry() {

        List<Posting> postings = new ArrayList<>(
                List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(100, GBP))));

        JournalEntry journalEntry = new JournalEntry(JournalId.newId(), "Sale of goods", postings);

        // Attempt to modify the postings list
        postings.add(Posting.debit(CASH, new Money(100, GBP)));
        assertThat(journalEntry.postings()).hasSize(2);
    }

    @Test
    void modifyingJournalEntryPostingsListThrowsException() {
        JournalEntry journalEntry = new JournalEntry(
                JournalId.newId(),
                "Sale of goods",
                List.of(Posting.debit(CASH, new Money(100, GBP)), Posting.credit(SALES, new Money(100, GBP))));

        assertThatThrownBy(() -> {

                    // Attempt to modify the postings list
                    journalEntry.postings().add(Posting.debit(CASH, new Money(100, GBP)));
                })
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void journalEntryWithNullPostingIsInvalid() {
        List<Posting> postings = Arrays.asList(Posting.debit(CASH, new Money(100, GBP)), null);

        assertThatThrownBy(() -> new JournalEntry(JournalId.newId(), "Sale", postings))
                .isInstanceOf(NullPointerException.class);
    }
}
