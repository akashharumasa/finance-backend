package com.vignesh.finance.dto.response;

import com.vignesh.finance.enums.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Set;

@Data
public class UserResponse {

    private Long id;
    private String username;
    private String email;
    private UserStatus status;
    private Set<String> roles;
    private LocalDateTime createdAt;
}