package com.utility.billing.dto.request;

import com.utility.billing.util.ValidationConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Request DTO for user self-registration.
 */
@Data
public class RegisterRequest {

    @NotBlank(message = "Full name must not be blank")
    @Size(max = 255, message = "Full name must not exceed 255 characters")
    private String fullName;

    @NotBlank(message = "Email must not be blank")
    @Email(message = "must be a valid email address")
    private String email;

    @Pattern(regexp = ValidationConstants.COUNTRY_CODE_PATTERN, message = "Country code must be in format +250")
    private String countryCode = ValidationConstants.DEFAULT_COUNTRY_CODE;

    @NotBlank(message = "Phone number must not be blank")
    @Pattern(regexp = ValidationConstants.PHONE_PATTERN, message = ValidationConstants.PHONE_MESSAGE)
    private String phoneNumber;

    @NotBlank(message = "National ID must not be blank")
    @Size(max = 50, message = "National ID must not exceed 50 characters")
    private String nationalId;

    @NotBlank(message = "Address must not be blank")
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @NotBlank(message = "Password must not be blank")
    @Pattern(regexp = ValidationConstants.PASSWORD_PATTERN, message = ValidationConstants.PASSWORD_MESSAGE)
    private String password;
}
