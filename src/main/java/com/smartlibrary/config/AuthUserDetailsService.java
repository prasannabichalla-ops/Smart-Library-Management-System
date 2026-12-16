package com.smartlibrary.config;

import com.smartlibrary.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Tells Spring Security how to find a user by email in our SQLite "users" table. */
@Service
public class AuthUserDetailsService implements UserDetailsService, UserDetailsPasswordService {

    private final UserRepository users;

    public AuthUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String clean = email == null ? "" : email.trim();
        return users.findByEmail(clean)
                .map(AppUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("No account with that email"));
    }

    /** Called automatically after an old Flask-style password was accepted: saves it again as BCrypt. */
    @Override
    public UserDetails updatePassword(UserDetails user, String newPassword) {
        AppUserDetails me = (AppUserDetails) user;
        users.updatePassword(me.getId(), newPassword);
        return me.withPasswordHash(newPassword);
    }
}
