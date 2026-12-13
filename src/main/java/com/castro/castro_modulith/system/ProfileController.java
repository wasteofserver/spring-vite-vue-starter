package com.castro.castro_modulith.system;

import com.castro.castro_modulith.common.Crumb;
import com.castro.castro_modulith.users.UserAdministrationService;
import com.castro.castro_modulith.users.UserAdministrationService.Profile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;

@Controller
public class ProfileController {
    private final UserAdministrationService users;
    private final SecurityContextRepository securityContexts = new HttpSessionSecurityContextRepository();

    public ProfileController(UserAdministrationService users) {
        this.users = users;
    }

    @GetMapping("/profile")
    public String ownProfile(Authentication authentication, Model model) {
        return show(findOwn(authentication), true, model);
    }

    @GetMapping("/settings/users/{userId}")
    public String userProfile(@PathVariable Long userId, Authentication authentication, Model model) {
        Profile profile = find(userId);
        return show(profile, profile.username().equals(authentication.getName()), model);
    }

    @PostMapping("/profile")
    public String updateOwn(@Valid @ModelAttribute("form") ProfileForm form, BindingResult errors,
                            Authentication authentication, Model model, RedirectAttributes redirect,
                            HttpServletRequest request, HttpServletResponse response) {
        return update(findOwn(authentication), true, form, errors, authentication, model, redirect, request, response);
    }

    @PostMapping("/profile/password")
    public String updatePassword(@Valid @ModelAttribute("passwordForm") PasswordChangeForm form, BindingResult errors,
                                 Authentication authentication, Model model, RedirectAttributes redirect) {
        Profile profile = findOwn(authentication);
        if (!Objects.equals(form.getNewPassword(), form.getConfirmPassword())) {
            errors.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match.");
        }
        if (!errors.hasErrors()) {
            if (users.changePassword(authentication.getName(), form.getCurrentPassword(), form.getNewPassword())) {
                redirect.addFlashAttribute("successMessage", "Password updated successfully.");
                return "redirect:/profile";
            }
            errors.rejectValue("currentPassword", "password.incorrect", "Current password is incorrect.");
        }
        return show(profile, true, model);
    }

    @PostMapping("/settings/users/{userId}")
    public String updateUser(@PathVariable Long userId, @Valid @ModelAttribute("form") ProfileForm form,
                             BindingResult errors, Authentication authentication, Model model,
                             RedirectAttributes redirect, HttpServletRequest request, HttpServletResponse response) {
        Profile profile = find(userId);
        return update(profile, profile.username().equals(authentication.getName()), form, errors,
                authentication, model, redirect, request, response);
    }


    private String update(Profile profile, boolean own, ProfileForm form, BindingResult errors,
                          Authentication authentication, Model model, RedirectAttributes redirect,
                          HttpServletRequest request, HttpServletResponse response) {
        if (!errors.hasErrors()) {
            try {
                users.updateProfile(profile.id(), form.getUsername(), form.getEmail(), form.getName(), form.getAvatarUrl());
                if (own && !profile.username().equals(form.getUsername())) {
                    Authentication updated = UsernamePasswordAuthenticationToken.authenticated(
                            form.getUsername(), authentication.getCredentials(), authentication.getAuthorities());
                    var context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(updated);
                    SecurityContextHolder.setContext(context);
                    securityContexts.saveContext(context, request, response);
                }
                redirect.addFlashAttribute("successMessage", "Profile updated successfully.");
                return "redirect:" + (own ? "/profile" : "/settings/users/" + profile.id());
            } catch (UserAdministrationService.UserAlreadyExistsException exception) {
                errors.reject("user.exists", exception.getMessage());
            } catch (DataIntegrityViolationException exception) {
                errors.reject("user.exists", "An account with that username or email already exists.");
            }
        }
        return render(profile, own, model);
    }

    private String show(Profile profile, boolean own, Model model) {
        ProfileForm form = new ProfileForm();
        form.setUsername(profile.username());
        form.setName(profile.name());
        form.setEmail(profile.email());
        form.setAvatarUrl(profile.avatarUrl() == null ? "" : profile.avatarUrl());
        model.addAttribute("form", form);
        return render(profile, own, model);
    }

    private String render(Profile profile, boolean own, Model model) {
        model.addAttribute("profile", profile);
        model.addAttribute("ownProfile", own);
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new PasswordChangeForm());
        }
        model.addAttribute("formAction", own ? "/profile" : "/settings/users/" + profile.id());
        model.addAttribute("crumbs", own ? new Crumb[] {new Crumb("Profile", "/profile")}
                : new Crumb[] {new Crumb("Settings", "/settings"), new Crumb("Users", "/settings/users"),
                new Crumb(profile.username(), null)});
        return "system/templates/user_profile";
    }

    private Profile findOwn(Authentication authentication) {
        return users.findProfileByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Profile find(Long id) {
        return users.findProfileById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}