package com.smartlibrary.config;

import com.smartlibrary.model.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** The signed-in person, as Spring Security sees them (kept in the login session). */
public class AppUserDetails implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final long id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final String role;      // "STUDENT" or "ADMIN"

    public AppUserDetails(User u) {
        this(u.getId(), u.getName(), u.getEmail(), u.getPassword(), u.getRole());
    }

    public AppUserDetails(long id, String name, String email, String passwordHash, String role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role == null ? "STUDENT" : role.toUpperCase(Locale.ROOT);
    }

    public AppUserDetails withPasswordHash(String newHash) {
        return new AppUserDetails(id, name, email, newHash, role);
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getFirstName() { return name == null ? "" : name.trim().split("\\s+")[0]; }
    public String getRole() { return role; }
    public boolean isAdmin() { return "ADMIN".equals(role); }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}
