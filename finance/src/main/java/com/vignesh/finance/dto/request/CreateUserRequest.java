package com.vignesh.finance.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

@Data
public class CreateUserRequest {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 20, message = "Username must be between 3 and 20 characters")
    // FIX: Added underscore to the allowed character set.
    // The original regex ^[a-zA-Z0-9]+$ rejected usernames like "viewer_test" and
    // "analyst_test" (which contain underscores), causing all create-user requests
    // from the test suite to return 400 Validation Failed.
    // Underscores are a standard, widely-accepted username character.
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "Username must contain only letters, numbers, or underscores")
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    // FIX: Removed @Pattern from the Set<String> type parameter.
    // Type-use constraint annotations on generic parameters (Set<@Pattern...>) are
    // unreliable across Hibernate Validator versions. Role validation already happens
    // in UserService.createUser() via RoleType.valueOf(), which throws
    // BadRequestException("Invalid role: ...") for any unrecognised value.
    @NotEmpty(message = "At least one role is required")
    private Set<String> roles;
}
