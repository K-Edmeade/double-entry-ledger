package io.github.kedmeade.ledger.account;

import io.github.kedmeade.ledger.domain.Account;
import io.github.kedmeade.ledger.domain.AccountId;
import io.github.kedmeade.ledger.domain.AccountType;
import io.github.kedmeade.ledger.domain.Money;
import io.github.kedmeade.ledger.exception.AccountNotFoundException;
import io.github.kedmeade.ledger.exception.AccountVersionConflictException;
import io.github.kedmeade.ledger.exception.CurrencyMismatchException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Currency;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    private final JdbcClient jdbcClient;

    public AccountRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /** Stores a newly opened account at version 0. Its balance must be zero: money only arrives through postings. */
    public void open(Account account) {
        Objects.requireNonNull(account, "Account cannot be null");
        if (account.balance().amountMinor() != 0) {
            throw new IllegalArgumentException("A new account must have a zero balance");
        }

        jdbcClient
                .sql("""
                        INSERT INTO accounts (account_id, name, account_type, currency)
                        VALUES (:accountId, :name, :type, :currency)
                        """)
                .param("accountId", account.id().value())
                .param("name", account.name())
                .param("type", account.type().name())
                .param("currency", account.currency().getCurrencyCode())
                .update();
    }

    public Optional<StoredAccount> findById(AccountId accountId) {
        Objects.requireNonNull(accountId, "Account ID cannot be null");

        return jdbcClient
                .sql("""
                        SELECT account_id, name, account_type, currency, balance, version
                        FROM accounts
                        WHERE account_id = :accountId
                        """)
                .param("accountId", accountId.value())
                .query(AccountRepository::toStoredAccount)
                .optional();
    }

    /**
     * Sets the balance of an account loaded earlier, only if nothing has changed it since: the update is guarded by
     * the version it was loaded at. The version goes up by one.
     */
    public void updateBalance(StoredAccount loaded, Money newBalance) {
        Objects.requireNonNull(loaded, "Loaded account cannot be null");
        Objects.requireNonNull(newBalance, "New balance cannot be null");
        Account account = loaded.account();
        if (!account.currency().equals(newBalance.currency())) {
            throw new CurrencyMismatchException(account.currency(), newBalance.currency());
        }

        int updated = jdbcClient
                .sql("""
                        UPDATE accounts
                        SET balance = :balance, version = version + 1
                        WHERE account_id = :accountId AND version = :expectedVersion
                        """)
                .param("balance", newBalance.amountMinor())
                .param("accountId", account.id().value())
                .param("expectedVersion", loaded.version())
                .update();

        if (updated == 0) {
            throw updateFailure(account.id(), loaded.version());
        }
    }

    // Zero rows updated means the account is gone or someone else changed it first; only the second is worth a retry.
    private RuntimeException updateFailure(AccountId accountId, long expectedVersion) {
        if (findById(accountId).isEmpty()) {
            return new AccountNotFoundException(accountId);
        }
        return new AccountVersionConflictException(accountId, expectedVersion);
    }

    private static StoredAccount toStoredAccount(ResultSet rs, int rowNum) throws SQLException {
        Currency currency = Currency.getInstance(rs.getString("currency"));
        Account account = new Account(
                new AccountId(rs.getObject("account_id", UUID.class)),
                rs.getString("name"),
                AccountType.valueOf(rs.getString("account_type")),
                currency,
                new Money(rs.getLong("balance"), currency));
        return new StoredAccount(account, rs.getLong("version"));
    }
}
