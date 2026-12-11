package com.castro.castro_modulith.system;

import com.castro.castro_modulith.common.Crumb;
import com.castro.castro_modulith.users.UserAdministrationService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/settings")
public class SystemPreferencesController {

    private final UserAdministrationService userAdministrationService;

    public SystemPreferencesController(UserAdministrationService userAdministrationService) {
        this.userAdministrationService = userAdministrationService;
    }

    @GetMapping
    public String settings(Model model) {
        model.addAttribute("crumbs", new Crumb[] {new Crumb("Settings", "/settings")});
        return "system/templates/settings_index";
    }

    @GetMapping("/users")
    public String users(@ModelAttribute("form") UserCreationForm form, Model model) {
        return renderUsersPage(form, model);
    }

    private String renderUsersPage(UserCreationForm form, Model model) {
        Crumb[] crumbs = new Crumb[] {
                new Crumb("Settings", "/settings"),
                new Crumb("Users", "/settings/users")
        };
        model.addAttribute("crumbs", crumbs);
        form.clearPassword();
        model.addAttribute("users", userAdministrationService.listUsers());
        return "system/templates/system_preferences_users";
    }

    @PostMapping("/users")
    public String createUser(@Valid @ModelAttribute("form") UserCreationForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return renderUsersPage(form, model);
        }

        try {
            userAdministrationService.createUser(new UserAdministrationService.CreateUserCommand(
                    form.getUsername(), form.getEmail(), form.getName(), form.getPassword(), form.getRole()));
        } catch (UserAdministrationService.UserAlreadyExistsException exception) {
            bindingResult.reject("user.exists", exception.getMessage());
            return renderUsersPage(form, model);
        } catch (DataIntegrityViolationException exception) {
            bindingResult.reject("user.exists", "An account with that username or email already exists.");
            return renderUsersPage(form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage", "User '" + form.getUsername() + "' created successfully.");
        return "redirect:/settings/users";
    }

    @PostMapping("/users/{userId}/disable")
    public String disableUser(@PathVariable Long userId, @AuthenticationPrincipal UserDetails currentUser,
                              RedirectAttributes redirectAttributes) {
        try {
            String username = userAdministrationService.disableUser(userId, currentUser.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "User '" + username + "' disabled.");
        } catch (UserAdministrationService.UserAdministrationException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/settings/users";
    }

    @PostMapping("/users/{userId}/enable")
    public String enableUser(@PathVariable Long userId, @AuthenticationPrincipal UserDetails currentUser,
                              RedirectAttributes redirectAttributes) {
        try {
            String username = userAdministrationService.enableUser(userId, currentUser.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "User '" + username + "' enabled.");
        } catch (UserAdministrationService.UserAdministrationException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/settings/users";
    }
}
