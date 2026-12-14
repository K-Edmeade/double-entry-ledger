package io.github.kedmeade.ledger.exception;

import io.github.kedmeade.ledger.domain.AccountId;

public class AccountVersionConflictException extends RuntimeException {

    private static final String MESSAGE = "Account %s is no longer at expected version %d";

    public AccountVersionConflictException(AccountId accountId, long expectedVersion) {
        super(MESSAGE.formatted(accountId.value(), expectedVersion));
    }
}
