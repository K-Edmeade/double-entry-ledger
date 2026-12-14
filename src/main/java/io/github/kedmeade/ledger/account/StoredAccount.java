package io.github.kedmeade.ledger.account;

import io.github.kedmeade.ledger.domain.Account;
import java.util.Objects;

/**
 * An account as loaded from storage. The version is only for optimistic locking: it guards a row derived from the
 * events (ADR-0004), so it stays out of the domain {@link Account}.
 *
 * <p>The constructor is package-private so only {@link AccountRepository} can create one. Outside this package the
 * only way to get a {@code StoredAccount}, and so a version to update with, is to load it.
 */
public final class StoredAccount {

    private final Account account;
    private final long version;

    StoredAccount(Account account, long version) {
        this.account = Objects.requireNonNull(account, "Account cannot be null");
        if (version < 0) {
            throw new IllegalArgumentException("Version cannot be negative");
        }
        this.version = version;
    }

    public Account account() {
        return account;
    }

    public long version() {
        return version;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StoredAccount that && version == that.version && account.equals(that.account);
    }

    @Override
    public int hashCode() {
        return Objects.hash(account, version);
    }

    @Override
    public String toString() {
        return "StoredAccount[account=" + account + ", version=" + version + "]";
    }
}
