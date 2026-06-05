package com.utility.billing.util;

import com.utility.billing.entity.Customer;
import com.utility.billing.entity.User;
import com.utility.billing.enums.Role;
import com.utility.billing.exception.UnauthorizedException;
import com.utility.billing.repository.CustomerRepository;
import com.utility.billing.security.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;


/**
 * Utility for resolving the current authenticated user and customer profile.
 */
@Component
@RequiredArgsConstructor
public class SecurityUtils {

    private final CustomUserDetailsService userDetailsService;
    private final CustomerRepository customerRepository;

    public String getCurrentUserEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new UnauthorizedException("Not authenticated");
        }
        return auth.getName();
    }

    public User getCurrentUser() {
        return userDetailsService.loadUserEntityByEmail(getCurrentUserEmail());
    }

    public boolean hasRole(Role role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        String roleName = role.name();
        for (GrantedAuthority authority : auth.getAuthorities()) {
            if (authority.getAuthority().equals(roleName)) {
                return true;
            }
        }
        return false;
    }

    public boolean isCustomer() {
        return hasRole(Role.ROLE_CUSTOMER);
    }

    public Customer getCurrentCustomer() {
        User user = getCurrentUser();
        return customerRepository.findByLinkedUserId(user.getId())
                .orElseThrow(() -> new UnauthorizedException("No customer profile linked to current user"));
    }

    public void verifyCustomerOwnership(String customerId) {
        if (isCustomer()) {
            Customer customer = getCurrentCustomer();
            if (!customer.getId().equals(customerId)) {
                throw new UnauthorizedException("Access denied: you can only access your own records");
            }
        }
    }
}
