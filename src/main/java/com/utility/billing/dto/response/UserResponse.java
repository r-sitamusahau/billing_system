package com.utility.billing.dto.response;

import com.utility.billing.enums.Role;
import com.utility.billing.enums.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Response DTO for user data without sensitive password field.
 */
@Data
public class UserResponse {

    private String id;
    private String fullName;
    private String email;
    private String countryCode;
    private String phoneNumber;
    private String fullPhone;
    private UserStatus status;
    private Role role;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
