package com.utility.billing.dto.response;

import com.utility.billing.enums.Role;
import com.utility.billing.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


/**
 * Response DTO returned after successful authentication.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String token;
    private String id;
    private String fullName;
    private String email;
    private String countryCode;
    private String phoneNumber;
    private String fullPhone;
    private UserStatus status;
    private Role role;
}
