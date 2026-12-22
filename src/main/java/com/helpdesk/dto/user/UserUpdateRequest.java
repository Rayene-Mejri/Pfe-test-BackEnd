package com.helpdesk.dto.user;

import com.helpdesk.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code password} est facultatif : absent, le mot de passe actuel est conservé. */
public record UserUpdateRequest(@NotBlank @Size(max = 80) String firstName,
                                @NotBlank @Size(max = 80) String lastName,
                                @NotBlank @Email @Size(max = 180) String email,
                                @Size(min = 8, max = 72) String password,
                                @Size(max = 30) String phone,
                                @Size(max = 100) String department,
                                @NotNull Role role,
                                @NotNull Boolean enabled) {
}
