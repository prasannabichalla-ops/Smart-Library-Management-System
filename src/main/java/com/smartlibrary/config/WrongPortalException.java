package com.smartlibrary.config;

import org.springframework.security.core.AuthenticationException;

/** The password was right, but the account belongs to the other login page (student vs admin). */
public class WrongPortalException extends AuthenticationException {
    private final String accountRole;

    public WrongPortalException(String accountRole) {
        super("Wrong login page for a " + accountRole + " account");
        this.accountRole = accountRole;
    }

    public String getAccountRole() {
        return accountRole;
    }
}
