package com.utility.billing.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request DTO for user authentication login.
 */
@Data
public class LoginRequest {

    @NotBlank(message = "Email must not be blank")
    @Email(message = "must be a valid email address")
    private String email;

    @NotBlank(message = "Password must not be blank")
    private String password;
}
