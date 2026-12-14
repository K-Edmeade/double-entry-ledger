package io.github.kedmeade.ledger.exception;

import io.github.kedmeade.ledger.domain.AccountId;

public class AccountNotFoundException extends RuntimeException {

    private static final String MESSAGE = "Account %s does not exist";

    public AccountNotFoundException(AccountId accountId) {
        super(MESSAGE.formatted(accountId.value()));
    }
}
