package com.vignesh.finance.dto.request;

import com.vignesh.finance.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.Set;

@Data
public class UserUpdateRequest {

    @Pattern(regexp = "^[a-zA-Z0-9]{3,20}$", message = "Username must be 3-20 alphanumeric characters")
    private String username;

    @Email(message = "Email should be valid")
    private String email;

    private UserStatus status;

    private Set<@Pattern(regexp = "(?i)^(VIEWER|ANALYST|ADMIN)$",
            message = "Roles must be VIEWER, ANALYST, or ADMIN") String> roles;
}