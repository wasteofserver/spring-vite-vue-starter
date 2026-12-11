package com.castro.castro_modulith.auth;

import com.castro.castro_modulith.users.UserAdministrationService;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserAdministrationService users;

    public DatabaseUserDetailsService(UserAdministrationService users) {
        this.users = users;
    }

    private static String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "ROLE_USER";
        }

        if (role.startsWith("ROLE_")) {
            return role;
        }

        return "ROLE_" + role;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(@NonNull String username) {

        var castroUser = users.findByUsernameOrEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return User
                .withUsername(castroUser.username())
                .password(castroUser.passwordHash())
                .authorities(normalizeRole(castroUser.role()))
                .disabled(!castroUser.enabled())
                .build();
    }

}
