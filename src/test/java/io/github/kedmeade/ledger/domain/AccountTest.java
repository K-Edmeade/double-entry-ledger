package io.github.kedmeade.ledger.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kedmeade.ledger.exception.CurrencyMismatchException;
import java.util.Currency;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AccountTest {

    private static final Currency GBP = Currency.getInstance("GBP");
    private static final Currency USD = Currency.getInstance("USD");
    private static final Money ZERO = new Money(0, GBP);

    @ParameterizedTest
    @MethodSource("validAccount")
    void shouldCreateValidAccount(
            AccountId accountId, String accountName, AccountType accountType, Currency currency, Money balance) {
        Account account = new Account(accountId, accountName, accountType, currency, balance);

        assertThat(account.id()).isEqualTo(accountId);
        assertThat(account.name()).isEqualTo(accountName);
        assertThat(account.type()).isEqualTo(accountType);
        assertThat(account.currency()).isEqualTo(currency);
        assertThat(account.balance()).isEqualTo(balance);
    }

    @Test
    void shouldOpenAccountWithZeroBalance() {
        AccountId accountId = AccountId.newId();

        Account account = Account.open(accountId, "Cash", AccountType.ASSET, GBP);

        assertThat(account.id()).isEqualTo(accountId);
        assertThat(account.balance()).isEqualTo(ZERO);
    }

    @Test
    void shouldAllowNegativeBalance() {
        Money negative = new Money(-10_000, GBP);

        Account account = new Account(AccountId.newId(), "Sales", AccountType.INCOME, GBP, negative);

        assertThat(account.balance()).isEqualTo(negative);
    }

    @Test
    void shouldNotAllowNullId() {
        assertThatThrownBy(() -> new Account(null, "Accounts Receivable", AccountType.ASSET, GBP, ZERO))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Account ID cannot be null");
    }

    @Test
    void shouldNotAllowNullName() {
        assertThatThrownBy(() -> new Account(AccountId.newId(), null, AccountType.ASSET, GBP, ZERO))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Account name cannot be null");
    }

    @Test
    void shouldNotAllowEmptyName() {
        assertThatThrownBy(() -> new Account(AccountId.newId(), "", AccountType.ASSET, GBP, ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Account name cannot be blank");
    }

    @Test
    void shouldNotAllowBlankName() {
        assertThatThrownBy(() -> new Account(AccountId.newId(), "   ", AccountType.ASSET, GBP, ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Account name cannot be blank");
    }

    @Test
    void shouldNotAllowNullType() {
        assertThatThrownBy(() -> new Account(AccountId.newId(), "Accounts Receivable", null, GBP, ZERO))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Account type cannot be null");
    }

    @Test
    void shouldNotAllowNullCurrency() {
        assertThatThrownBy(() -> new Account(AccountId.newId(), "Accounts Receivable", AccountType.ASSET, null, ZERO))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Account currency cannot be null");
    }

    @Test
    void shouldNotAllowNullBalance() {
        assertThatThrownBy(() -> new Account(AccountId.newId(), "Accounts Receivable", AccountType.ASSET, GBP, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Account balance cannot be null");
    }

    @Test
    void shouldNotAllowBalanceInDifferentCurrency() {
        Money dollars = new Money(0, USD);

        assertThatThrownBy(() -> new Account(AccountId.newId(), "Cash", AccountType.ASSET, GBP, dollars))
                .isInstanceOf(CurrencyMismatchException.class)
                .hasMessageContaining("GBP")
                .hasMessageContaining("USD");
    }

    static Stream<Arguments> validAccount() {
        return Stream.of(
                Arguments.of(AccountId.newId(), "Accounts Receivable", AccountType.ASSET, GBP, ZERO),
                Arguments.of(AccountId.newId(), "Accounts Payable", AccountType.LIABILITY, GBP, new Money(-500, GBP)));
    }
}
