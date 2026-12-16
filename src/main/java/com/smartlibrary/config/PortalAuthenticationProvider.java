package com.smartlibrary.config;

import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Checks email + password like normal, then makes sure the account type matches the login page:
 * the Student Login only accepts students and the Admin Login only accepts admins.
 * (The type is checked only AFTER the password is correct, so wrong guesses reveal nothing.)
 */
public class PortalAuthenticationProvider extends DaoAuthenticationProvider {

    private final String requiredRole;   // "STUDENT" or "ADMIN"

    public PortalAuthenticationProvider(UserDetailsService users, PasswordEncoder encoder,
                                        UserDetailsPasswordService passwordService, String requiredRole) {
        super();
        setUserDetailsService(users);
        setPasswordEncoder(encoder);
        setUserDetailsPasswordService(passwordService);
        setHideUserNotFoundExceptions(false);   // lets us say "no account with that email"
        this.requiredRole = requiredRole;
    }

    @Override
    protected void additionalAuthenticationChecks(UserDetails userDetails,
                                                  UsernamePasswordAuthenticationToken authentication)
            throws AuthenticationException {
        super.additionalAuthenticationChecks(userDetails, authentication);   // password check
        boolean hasRole = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + requiredRole));
        if (!hasRole) {
            throw new WrongPortalException(requiredRole.equals("ADMIN") ? "student" : "admin");
        }
    }
}
