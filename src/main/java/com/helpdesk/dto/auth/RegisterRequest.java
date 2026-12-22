package com.helpdesk.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code technician} : demande d'accès technicien. Le compte reste UTILISATEUR jusqu'à validation par un admin. */
public record RegisterRequest(@NotBlank @Size(max = 80) String firstName,
                              @NotBlank @Size(max = 80) String lastName,
                              @NotBlank @Email @Size(max = 180) String email,
                              @NotBlank @Size(min = 8, max = 72) String password,
                              @Size(max = 30) String phone,
                              @Size(max = 100) String department,
                              boolean technician) {
}
