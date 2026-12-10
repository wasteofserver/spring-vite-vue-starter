package com.castro.castro_modulith.auth;

import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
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

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public SetupController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String setupForm(Model model) {
        if (userRepository.count() > 0) {
            return "redirect:/login";
        }

        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new SetupForm("", "", "", ""));
        }

        return "auth/templates/setup";
    }

    @PostMapping
    public String createFirstUser(@Valid SetupForm form, BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        if (userRepository.count() > 0) {
            return "redirect:/login";
        }

        if (userRepository.existsByUsername(form.username())) {
            bindingResult.rejectValue("username", "username.exists", "Username is already taken");
        }

        if (userRepository.existsByEmail(form.email())) {
            bindingResult.rejectValue("email", "email.exists", "Email is already taken");
        }

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.form", bindingResult);
            redirectAttributes.addFlashAttribute("form", form);
            return "redirect:/setup";
        }

        CastroUser castroUser = new CastroUser();
        castroUser.setUsername(form.username());
        castroUser.setEmail(form.email());
        castroUser.setName(form.name());
        castroUser.setPasswordHash(passwordEncoder.encode(form.password()));
        castroUser.setRole("ADMIN");
        castroUser.setEnabled(true);

        userRepository.save(castroUser);
        return "redirect:/login?created";
    }


}
