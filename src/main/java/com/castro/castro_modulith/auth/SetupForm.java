package com.castro.castro_modulith.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

public record SetupForm(
        @NotBlank
        @Size(min = 3, max = 50)
        String username,

        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(min = 2, max = 150)
        String name,

        @NotBlank
        @Size(min = 2, max = 100)
        String password
) implements Serializable {
}
