package com.utility.billing.service;

import com.utility.billing.entity.Customer;
import com.utility.billing.entity.User;
import com.utility.billing.enums.CustomerStatus;
import com.utility.billing.enums.Role;
import com.utility.billing.exception.DuplicateResourceException;
import com.utility.billing.repository.CustomerRepository;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Links ROLE_CUSTOMER users to a customer profile for bills and notifications.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerProfileLinker {

    private final CustomerRepository customerRepository;
    private final SimpleIdGenerator idGenerator;

    /**
     * Links a customer user to an existing customer profile by email (admin-created accounts).
     * Does not create a new profile — customers must exist via {@code POST /customers} or self-register.
     */
    @Transactional
    public void linkCustomerProfileIfNeeded(User user) {
        if (user.getRole() != Role.ROLE_CUSTOMER) {
            return;
        }

        if (customerRepository.findByLinkedUserId(user.getId()).isPresent()) {
            log.info("Customer profile already linked for user: {}", user.getEmail());
            return;
        }

        if (customerRepository.existsByEmail(user.getEmail())) {
            Customer existing = customerRepository.findByEmail(user.getEmail()).orElseThrow();
            existing.setLinkedUser(user);
            customerRepository.save(existing);
            log.info("Linked existing customer {} to user {}", existing.getId(), user.getEmail());
            return;
        }

        log.warn("No customer profile for ROLE_CUSTOMER user {} — create customer record first", user.getEmail());
    }

    @Transactional
    public void linkCustomerProfileIfNeeded(User user, String nationalId, String address) {
        if (user.getRole() != Role.ROLE_CUSTOMER) {
            return;
        }

        if (customerRepository.findByLinkedUserId(user.getId()).isPresent()) {
            log.info("Customer profile already linked for user: {}", user.getEmail());
            return;
        }

        if (customerRepository.existsByEmail(user.getEmail())) {
            Customer existing = customerRepository.findByEmail(user.getEmail()).orElseThrow();
            if (!existing.getNationalId().equals(nationalId)) {
                throw new DuplicateResourceException(
                        "Email is already registered to a customer with a different national ID");
            }
            existing.setLinkedUser(user);
            customerRepository.save(existing);
            log.info("Linked existing customer {} to user {}", existing.getId(), user.getEmail());
            return;
        }

        Customer customer = Customer.builder()
                .id(idGenerator.nextCustomerId())
                .fullName(user.getFullName())
                .nationalId(nationalId)
                .email(user.getEmail())
                .countryCode(user.getCountryCode())
                .phoneNumber(user.getPhoneNumber())
                .address(address)
                .status(CustomerStatus.ACTIVE)
                .linkedUser(user)
                .build();

        customerRepository.save(customer);
        // Welcome email is sent via CustomerService.create(); registration email covers ROLE_CUSTOMER signup
        log.info("Auto-created customer profile {} for user {}", customer.getId(), user.getEmail());
    }
}
