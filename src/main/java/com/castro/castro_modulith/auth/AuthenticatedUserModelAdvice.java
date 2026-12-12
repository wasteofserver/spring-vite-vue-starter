package com.castro.castro_modulith.auth;

import com.castro.castro_modulith.users.UserAdministrationService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

@ControllerAdvice
public class AuthenticatedUserModelAdvice {

    private static final String DEFAULT_AVATAR_URL = "https://www.gravatar.com/avatar/?d=mp&s=40";

    private final UserAdministrationService users;

    public AuthenticatedUserModelAdvice(UserAdministrationService users) {
        this.users = users;
    }

    private static String gravatarUrl(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(normalizedEmail.getBytes(StandardCharsets.UTF_8));
            return "https://www.gravatar.com/avatar/" + HexFormat.of().formatHex(hash) + "?d=identicon&s=30";
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    @ModelAttribute
    public void addAuthenticatedUser(Model model, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return;
        }

        String username = authentication.getName();
        model.addAttribute("currentUsername", username);
        var currentUser = users.findByUsername(username);
        model.addAttribute("currentUserIsAdmin", currentUser
                .map(UserAdministrationService.UserAccount::role)
                .map(role -> ("ADMIN".equalsIgnoreCase(role)
                        || "ROLE_ADMIN".equalsIgnoreCase(role)))
                .orElse(false));
        var profile = users.findProfileByUsername(username);
        String avatarUrl = profile.map(UserAdministrationService.Profile::avatarUrl)
                .filter(url -> !url.isBlank())
                .orElseGet(() -> profile.map(UserAdministrationService.Profile::email)
                        .filter(email -> !email.isBlank())
                        .map(AuthenticatedUserModelAdvice::gravatarUrl)
                        .orElse(DEFAULT_AVATAR_URL));
        model.addAttribute("currentUserAvatarUrl", avatarUrl);
    }
}
