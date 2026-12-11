package com.castro.castro_modulith.auth;

import com.castro.castro_modulith.users.UserAdministrationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/setup")
public class SetupController {

    private final UserAdministrationService users;

    public SetupController(UserAdministrationService users) {
        this.users = users;
    }

    @GetMapping
    public String setupForm(Model model) {
        if (users.count() > 0) {
            return "redirect:/login";
        }

        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new SetupForm("", "", "", ""));
        }

        return "auth/templates/setup";
    }

    @PostMapping
    public String createFirstUser(@Valid SetupForm form, BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        if (users.count() > 0) {
            return "redirect:/login";
        }

        if (users.existsByUsername(form.username())) {
            bindingResult.rejectValue("username", "username.exists", "Username is already taken");
        }

        if (users.existsByEmail(form.email())) {
            bindingResult.rejectValue("email", "email.exists", "Email is already taken");
        }

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.form", bindingResult);
            redirectAttributes.addFlashAttribute("form", form);
            return "redirect:/setup";
        }

        users.createUser(new UserAdministrationService.CreateUserCommand(
                form.username(), form.email(), form.name(), form.password(), "ADMIN"));
        return "redirect:/login?created";
    }


}
