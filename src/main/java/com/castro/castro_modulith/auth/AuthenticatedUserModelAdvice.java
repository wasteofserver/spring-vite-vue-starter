package com.castro.castro_modulith.auth;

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

    private final UserRepository userRepository;

    public AuthenticatedUserModelAdvice(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @ModelAttribute
    public void addAuthenticatedUser(Model model, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return;
        }

        String username = authentication.getName();
        model.addAttribute("currentUsername", username);
        String avatarUrl = userRepository.findByUsername(username)
                .map(CastroUser::getEmail)
                .filter(email -> email != null && !email.isBlank())
                .map(AuthenticatedUserModelAdvice::gravatarUrl)
                .orElse(DEFAULT_AVATAR_URL);
        model.addAttribute("currentUserAvatarUrl", avatarUrl);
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
}
