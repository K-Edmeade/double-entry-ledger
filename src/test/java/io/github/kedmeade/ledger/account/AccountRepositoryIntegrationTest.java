package io.github.kedmeade.ledger.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kedmeade.ledger.TestcontainersConfiguration;
import io.github.kedmeade.ledger.domain.Account;
import io.github.kedmeade.ledger.domain.AccountId;
import io.github.kedmeade.ledger.domain.AccountType;
import io.github.kedmeade.ledger.domain.Money;
import io.github.kedmeade.ledger.exception.AccountNotFoundException;
import io.github.kedmeade.ledger.exception.AccountVersionConflictException;
import io.github.kedmeade.ledger.exception.CurrencyMismatchException;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AccountRepositoryIntegrationTest {

    private static final Currency GBP = Currency.getInstance("GBP");
    private static final Currency USD = Currency.getInstance("USD");

    @Autowired
    private AccountRepository accountRepository;

    private Account openCash() {
        Account account = Account.open(AccountId.newId(), "Cash", AccountType.ASSET, GBP);
        accountRepository.open(account);
        return account;
    }

    private StoredAccount load(Account account) {
        return accountRepository.findById(account.id()).orElseThrow();
    }

    @Test
    void openedAccountIsLoadedWithZeroBalanceAtVersionZero() {
        Account account = openCash();

        StoredAccount stored = load(account);

        assertThat(stored.account()).isEqualTo(account);
        assertThat(stored.account().balance()).isEqualTo(new Money(0, GBP));
        assertThat(stored.version()).isZero();
    }

    @Test
    void loadingAnUnknownAccountReturnsEmpty() {
        assertThat(accountRepository.findById(AccountId.newId())).isEmpty();
    }

    @Test
    void openingTheSameAccountTwiceIsRejected() {
        Account account = openCash();

        assertThatThrownBy(() -> accountRepository.open(account)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void openingAnAccountWithANonZeroBalanceIsRejected() {
        Account account = new Account(AccountId.newId(), "Cash", AccountType.ASSET, GBP, new Money(100, GBP));

        assertThatThrownBy(() -> accountRepository.open(account))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("A new account must have a zero balance");

        assertThat(accountRepository.findById(account.id())).isEmpty();
    }

    @Test
    void updateAtTheLoadedVersionSetsTheBalanceAndIncrementsTheVersion() {
        Account account = openCash();

        accountRepository.updateBalance(load(account), new Money(10_000, GBP));

        StoredAccount stored = load(account);
        assertThat(stored.account().balance()).isEqualTo(new Money(10_000, GBP));
        assertThat(stored.version()).isEqualTo(1);
    }

    @Test
    void balanceCanBeStoredAsNegative() {
        Account account = Account.open(AccountId.newId(), "Sales", AccountType.INCOME, GBP);
        accountRepository.open(account);

        accountRepository.updateBalance(load(account), new Money(-10_000, GBP));

        assertThat(load(account).account().balance()).isEqualTo(new Money(-10_000, GBP));
    }

    @Test
    void updateFromAStaleLoadThrowsConflictAndChangesNothing() {
        Account account = openCash();
        StoredAccount stale = load(account);
        accountRepository.updateBalance(load(account), new Money(10_000, GBP));

        assertThatThrownBy(() -> accountRepository.updateBalance(stale, new Money(99_999, GBP)))
                .isInstanceOf(AccountVersionConflictException.class)
                .hasMessageContaining("is no longer at expected version 0");

        StoredAccount stored = load(account);
        assertThat(stored.account().balance()).isEqualTo(new Money(10_000, GBP));
        assertThat(stored.version()).isEqualTo(1);
    }

    @Test
    void updatingAnAccountThatWasNeverStoredThrowsNotFound() {
        Account account = Account.open(AccountId.newId(), "Cash", AccountType.ASSET, GBP);
        StoredAccount neverStored = new StoredAccount(account, 0);

        assertThatThrownBy(() -> accountRepository.updateBalance(neverStored, new Money(10_000, GBP)))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("does not exist");
    }

    @Test
    void updatingWithADifferentCurrencyThrowsMismatchAndChangesNothing() {
        Account account = openCash();

        assertThatThrownBy(() -> accountRepository.updateBalance(load(account), new Money(10_000, USD)))
                .isInstanceOf(CurrencyMismatchException.class)
                .hasMessageContaining("GBP")
                .hasMessageContaining("USD");

        StoredAccount stored = load(account);
        assertThat(stored.account().balance()).isEqualTo(new Money(0, GBP));
        assertThat(stored.version()).isZero();
    }
}
