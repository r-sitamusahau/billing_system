package com.utility.billing.dto.request;

import com.utility.billing.enums.CustomerStatus;
import com.utility.billing.util.ValidationConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;


/**
 * Request DTO for creating or updating customer records.
 */
@Data
public class CustomerRequest {

    @NotBlank(message = "Full name must not be blank")
    private String fullName;

    @NotBlank(message = "National ID must not be blank")
    private String nationalId;

    @NotBlank(message = "Email must not be blank")
    @Email(message = "must be a valid email address")
    private String email;

    @Pattern(regexp = ValidationConstants.COUNTRY_CODE_PATTERN, message = "Country code must be in format +250")
    private String countryCode = ValidationConstants.DEFAULT_COUNTRY_CODE;

    @NotBlank(message = "Phone number must not be blank")
    @Pattern(regexp = ValidationConstants.PHONE_PATTERN, message = ValidationConstants.PHONE_MESSAGE)
    private String phoneNumber;

    @NotBlank(message = "Address must not be blank")
    private String address;

    @NotNull(message = "Status must not be null")
    private CustomerStatus status;

    private String linkedUserId;
}
