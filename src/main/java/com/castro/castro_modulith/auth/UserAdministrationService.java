package com.castro.castro_modulith.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserAdministrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public UserAdministrationService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                                     JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    private static String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "USER";
        }
        return role.startsWith("ROLE_") ? role.substring("ROLE_".length()) : role;
    }

    private static boolean isAdmin(String role) {
        return "ADMIN".equals(normalizeRole(role).toUpperCase(Locale.ROOT));
    }

    @Transactional(readOnly = true)
    public List<UserView> listUsers() {
        return userRepository.findAllByOrderByUsernameAsc().stream()
                .map(user -> new UserView(user.getId(), user.getUsername(), user.getEmail(), user.getName(),
                        normalizeRole(user.getRole()), user.isEnabled()))
                .toList();
    }

    @Transactional
    public void createUser(UserCreationForm form) {
        if (userRepository.existsByUsername(form.getUsername())) {
            throw new UserAlreadyExistsException("Username is already taken");
        }
        if (userRepository.existsByEmail(form.getEmail())) {
            throw new UserAlreadyExistsException("Email is already taken");
        }
        if (!"USER".equals(form.getRole()) && !"ADMIN".equals(form.getRole())) {
            throw new IllegalArgumentException("Choose a valid user role");
        }

        CastroUser user = new CastroUser();
        user.setUsername(form.getUsername());
        user.setEmail(form.getEmail());
        user.setName(form.getName());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setRole(form.getRole());
        user.setEnabled(true);
        userRepository.saveAndFlush(user);
    }

    @Transactional
    public void disableUser(Long userId, String actingUsername) {
        CastroUser user = userRepository.findById(userId)
                .orElseThrow(() -> new UserAdministrationException("That user could not be found."));

        if (user.getUsername().equals(actingUsername)) {
            throw new UserAdministrationException("You cannot disable your own account.");
        }
        if (!user.isEnabled()) {
            return;
        }

        if (userRepository.disableUnlessLastEnabledAdmin(userId) == 0) {
            CastroUser currentUser = userRepository.findById(userId)
                    .orElseThrow(() -> new UserAdministrationException("That user could not be found."));
            if (currentUser.isEnabled() && isAdmin(currentUser.getRole())) {
                throw new UserAdministrationException("The last enabled administrator cannot be disabled.");
            }
        }

        jdbcTemplate.update("DELETE FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?", user.getUsername());
    }

    public record UserView(Long id, String username, String email, String name, String role, boolean enabled) {
    }

    public static class UserAdministrationException extends RuntimeException {
        public UserAdministrationException(String message) {
            super(message);
        }
    }

    public static class UserAlreadyExistsException extends RuntimeException {
        public UserAlreadyExistsException(String message) {
            super(message);
        }
    }
}
