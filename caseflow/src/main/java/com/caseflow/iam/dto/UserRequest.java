package com.caseflow.iam.dto;

import com.caseflow.iam.entity.User;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UserRequest {
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotNull(message = "Role is required")
    private User.Role role;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    private String email;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^\\d{10}$", message = "Phone number must be exactly 10 digits")
    private String phone;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
    private String password;

    public void validateEmailForRole() {
        if (role != null && role != User.Role.ADMIN) {
            if (!email.toLowerCase().endsWith("@gmail.com")) {
                throw new IllegalArgumentException("Non-admin users must register with a @gmail.com email address");
            }
        }
    }
}
