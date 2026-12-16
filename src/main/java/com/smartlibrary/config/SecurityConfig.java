package com.smartlibrary.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Who can open which page.
 *
 *   /admin/**   -> only role ADMIN (login page: /admin/login)
 *   everything else except the public pages -> only role STUDENT (login page: /login)
 *   public: home, login, register, css/js/images
 *
 * CSRF protection is ON (every form carries a hidden token), so other websites cannot
 * trick a logged-in admin into pressing "Remove member".
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new LegacyAwarePasswordEncoder();
    }

    /** Rules for the admin area. */
    @Bean
    @Order(1)
    public SecurityFilterChain adminChain(HttpSecurity http, AuthUserDetailsService users,
                                          PasswordEncoder encoder) throws Exception {
        http.securityMatcher("/admin/**")
            .authenticationProvider(new PortalAuthenticationProvider(users, encoder, users, "ADMIN"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/admin/login").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .formLogin(form -> form
                .loginPage("/admin/login")
                .loginProcessingUrl("/admin/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/admin", true)
                .failureHandler(failureHandler("/admin/login")))
            .exceptionHandling(ex -> ex
                // A student who tries to open an admin page is sent back to the student dashboard.
                .accessDeniedHandler((req, res, e) -> res.sendRedirect(req.getContextPath() + "/dashboard")));
        return http.build();
    }

    /** Rules for everything else (student area + public pages). */
    @Bean
    @Order(2)
    public SecurityFilterChain studentChain(HttpSecurity http, AuthUserDetailsService users,
                                            PasswordEncoder encoder) throws Exception {
        http.authenticationProvider(new PortalAuthenticationProvider(users, encoder, users, "STUDENT"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/register", "/error", "/favicon.ico",
                        "/css/**", "/js/**", "/images/**").permitAll()
                .anyRequest().hasRole("STUDENT"))
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/dashboard", true)
                .failureHandler(failureHandler("/login")))
            .logout(logout -> logout
                .logoutUrl("/logout")                    // must be a POST form (CSRF-protected)
                .logoutSuccessHandler(SecurityConfig::afterLogout)
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID"))
            .exceptionHandling(ex -> ex
                // An admin who opens a student page is sent to the admin dashboard.
                .accessDeniedHandler((req, res, e) -> res.sendRedirect(req.getContextPath() + "/admin")));
        return http.build();
    }

    private static void afterLogout(HttpServletRequest req, HttpServletResponse res, Authentication auth)
            throws IOException {
        boolean admin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        res.sendRedirect(req.getContextPath() + (admin ? "/admin/login?logout" : "/login?logout"));
    }

    /** Turns a failed login into /login?error=CODE so the page can show a helpful message. */
    private static AuthenticationFailureHandler failureHandler(String loginPage) {
        return (HttpServletRequest req, HttpServletResponse res, org.springframework.security.core.AuthenticationException ex) -> {
            String code;
            if (ex instanceof UsernameNotFoundException) {
                code = "email";
            } else if (ex instanceof BadCredentialsException) {
                code = "password";
            } else if (ex instanceof WrongPortalException wp) {
                code = "portal-" + wp.getAccountRole();
            } else {
                code = "other";
            }
            String email = req.getParameter("email");
            String target = req.getContextPath() + loginPage + "?error=" + code;
            if (email != null && !email.isBlank() && email.length() <= 150) {
                target += "&email=" + URLEncoder.encode(email.trim(), StandardCharsets.UTF_8);
            }
            res.sendRedirect(target);
        };
    }
}
