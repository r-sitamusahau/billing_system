package com.utility.billing.dto.request;

import com.utility.billing.enums.Role;
import com.utility.billing.enums.UserStatus;
import com.utility.billing.util.ValidationConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Request DTO for creating or updating system users.
 */
@Data
public class UserRequest {

    @NotBlank(message = "Full name must not be blank")
    @Size(max = 255)
    private String fullName;

    @NotBlank(message = "Email must not be blank")
    @Email(message = "must be a valid email address")
    private String email;

    @Pattern(regexp = ValidationConstants.COUNTRY_CODE_PATTERN, message = "Country code must be in format +250")
    private String countryCode = ValidationConstants.DEFAULT_COUNTRY_CODE;

    @NotBlank(message = "Phone number must not be blank")
    @Pattern(regexp = ValidationConstants.PHONE_PATTERN, message = ValidationConstants.PHONE_MESSAGE)
    private String phoneNumber;

    @Pattern(regexp = ValidationConstants.PASSWORD_PATTERN, message = ValidationConstants.PASSWORD_MESSAGE)
    private String password;

    @NotNull(message = "Status must not be null")
    private UserStatus status;

    @NotNull(message = "Role must not be null")
    private Role role;
}
