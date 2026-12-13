package com.castro.castro_modulith.users;

import com.castro.castro_modulith.users.internal.CastroUser;
import com.castro.castro_modulith.users.internal.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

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
    public long count() {
        return userRepository.count();
    }

    @Transactional(readOnly = true)
    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> findByUsername(String username) {
        return userRepository.findByUsername(username).map(UserAdministrationService::toUserAccount);
    }

    @Transactional(readOnly = true)
    public Optional<Profile> findProfileById(Long id) {
        return userRepository.findById(id).map(UserAdministrationService::toProfile);
    }

    @Transactional(readOnly = true)
    public Optional<Profile> findProfileByUsername(String username) {
        return userRepository.findByUsername(username).map(UserAdministrationService::toProfile);
    }

    @Transactional
    public boolean changePassword(String username, String currentPassword, String newPassword) {
        CastroUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserAdministrationException("That user could not be found."));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            return false;
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.saveAndFlush(user);
        String currentSessionId = currentSessionIdFor(username);
        if (currentSessionId == null) {
            jdbcTemplate.update("DELETE FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?", username);
        } else {
            jdbcTemplate.update("DELETE FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ? AND SESSION_ID <> ?",
                    username, currentSessionId);
        }
        return true;
    }

    @Transactional
    public Profile updateProfile(Long id, String username, String email, String name, String avatarUrl) {
        CastroUser user = userRepository.findById(id)
                .orElseThrow(() -> new UserAdministrationException("That user could not be found."));
        if (userRepository.findByUsername(username).filter(existing -> !existing.getId().equals(id)).isPresent()) {
            throw new UserAlreadyExistsException("Username is already taken");
        }
        if (userRepository.findByEmail(email).filter(existing -> !existing.getId().equals(id)).isPresent()) {
            throw new UserAlreadyExistsException("Email is already taken");
        }

        String oldUsername = user.getUsername();
        user.setUsername(username);
        user.setEmail(email);
        user.setName(name);
        user.setAvatarUrl(avatarUrl);
        userRepository.saveAndFlush(user);

        if (!oldUsername.equals(username)) {
            String currentSessionId = currentSessionIdFor(oldUsername);
            if (currentSessionId == null) {
                jdbcTemplate.update("DELETE FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?", oldUsername);
            } else {
                jdbcTemplate.update("DELETE FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ? AND SESSION_ID <> ?",
                        oldUsername, currentSessionId);
            }
        }
        return toProfile(user);
    }

    private static String currentSessionIdFor(String username) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || !username.equals(authentication.getName())
                || !(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        HttpSession session = request.getSession(false);
        return session == null ? null : session.getId();
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> findByUsernameOrEmail(String usernameOrEmail) {
        return userRepository.findByUsername(usernameOrEmail)
                .or(() -> userRepository.findByEmail(usernameOrEmail))
                .map(UserAdministrationService::toUserAccount);
    }

    private static UserAccount toUserAccount(CastroUser user) {
        return new UserAccount(user.getId(), user.getUsername(), user.getEmail(), user.getPasswordHash(),
                user.getName(), user.getRole(), user.getLastLoginAt(), user.isEnabled());
    }

    private static Profile toProfile(CastroUser user) {
        return new Profile(user.getId(), user.getUsername(), user.getEmail(), user.getName(), user.getAvatarUrl());
    }

    @Transactional(readOnly = true)
    public List<UserView> listUsers() {
        return userRepository.findAllByOrderByUsernameAsc().stream()
                .map(user -> new UserView(user.getId(), user.getUsername(), user.getEmail(), user.getName(),
                        normalizeRole(user.getRole()), user.isEnabled()))
                .toList();
    }

    @Transactional
    public void createUser(CreateUserCommand command) {
        if (userRepository.existsByUsername(command.username())) {
            throw new UserAlreadyExistsException("Username is already taken");
        }
        if (userRepository.existsByEmail(command.email())) {
            throw new UserAlreadyExistsException("Email is already taken");
        }
        if (!"USER".equals(command.role()) && !"ADMIN".equals(command.role())) {
            throw new IllegalArgumentException("Choose a valid user role");
        }

        CastroUser user = new CastroUser();
        user.setUsername(command.username());
        user.setEmail(command.email());
        user.setName(command.name());
        user.setPasswordHash(passwordEncoder.encode(command.password()));
        user.setRole(command.role());
        user.setEnabled(true);
        userRepository.saveAndFlush(user);
    }

    @Transactional
    public String disableUser(Long userId, String actingUsername) {
        CastroUser user = userRepository.findById(userId)
                .orElseThrow(() -> new UserAdministrationException("That user could not be found."));

        if (user.getUsername().equals(actingUsername)) {
            throw new UserAdministrationException("You cannot disable your own account.");
        }
        if (!user.isEnabled()) {
            return user.getUsername();
        }

        if (userRepository.disableUnlessLastEnabledAdmin(userId) == 0) {
            CastroUser currentUser = userRepository.findById(userId)
                    .orElseThrow(() -> new UserAdministrationException("That user could not be found."));
            if (currentUser.isEnabled() && isAdmin(currentUser.getRole())) {
                throw new UserAdministrationException("The last enabled administrator cannot be disabled.");
            }
        }

        jdbcTemplate.update("DELETE FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?", user.getUsername());
        return user.getUsername();
    }

    @Transactional
    public String enableUser(Long userId, String actingUsername) {
        CastroUser user = userRepository.findById(userId)
                .orElseThrow(() -> new UserAdministrationException("That user could not be found."));

        if (user.getUsername().equals(actingUsername)) {
            throw new UserAdministrationException("You cannot enable your own account.");
        }
        if (user.isEnabled()) {
            return user.getUsername();
        }

        if (userRepository.enableById(userId) == 0) {
            CastroUser currentUser = userRepository.findById(userId)
                    .orElseThrow(() -> new UserAdministrationException("That user could not be found."));
            if (currentUser.isEnabled() && isAdmin(currentUser.getRole())) {
                throw new UserAdministrationException("The last enabled administrator cannot be disabled.");
            }
        }

        jdbcTemplate.update("DELETE FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?", user.getUsername());
        return user.getUsername();
    }

    public record CreateUserCommand(String username, String email, String name, String password, String role) {
    }

    public record UserAccount(Long id, String username, String email, String passwordHash, String name,
                              String role, LocalDateTime lastLoginAt, boolean enabled) {
    }

    public record Profile(Long id, String username, String email, String name, String avatarUrl) {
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
