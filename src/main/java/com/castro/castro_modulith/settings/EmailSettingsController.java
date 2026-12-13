package com.castro.castro_modulith.settings;

import com.castro.castro_modulith.common.Crumb;
import com.castro.castro_modulith.users.UserAdministrationService;
import com.castro.castro_modulith.users.UserAdministrationService.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/settings/email")
public class EmailSettingsController {
    private final UserAdministrationService users;
    private final ProfileMailService mail;
    private final Environment environment;

    public EmailSettingsController(UserAdministrationService users, ProfileMailService mail, Environment environment) {
        this.users = users;
        this.mail = mail;
        this.environment = environment;
    }

    @GetMapping
    public String emailSettings(Authentication authentication, Model model) {
        model.addAttribute("crumbs", new Crumb[] {new Crumb("Settings", "/settings"), new Crumb("Email", "/settings/email")});
        model.addAttribute("recipient", findOwn(authentication).email());
        model.addAttribute("smtpHost", setting("spring.mail.host"));
        model.addAttribute("smtpPort", setting("spring.mail.port"));
        model.addAttribute("smtpUsername", setting("spring.mail.username"));
        model.addAttribute("fromAddress", setting("app.mail.from"));
        model.addAttribute("smtpSsl", setting("spring.mail.ssl.enabled"));
        model.addAttribute("smtpAuth", setting("spring.mail.properties.mail.smtp.auth"));
        model.addAttribute("smtpStarttls", setting("spring.mail.properties.mail.smtp.starttls.enable"));
        return "settings/templates/system_preferences_email";
    }

    @PostMapping("/test")
    public String testEmail(Authentication authentication, RedirectAttributes redirect) {
        Profile profile = findOwn(authentication);
        try {
            mail.sendTestEmail(profile.email());
            redirect.addFlashAttribute("successMessage", "Test email sent to " + profile.email() + ".");
        } catch (IllegalStateException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/settings/email";
    }

    private Profile findOwn(Authentication authentication) {
        return users.findProfileByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String setting(String name) {
        String value = environment.getProperty(name);
        return value == null || value.isBlank() ? "Not configured" : value;
    }
}