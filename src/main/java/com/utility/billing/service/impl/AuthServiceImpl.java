package com.utility.billing.service.impl;

import com.utility.billing.dto.request.LoginRequest;
import com.utility.billing.dto.request.RegisterRequest;
import com.utility.billing.dto.response.AuthResponse;
import com.utility.billing.entity.User;
import com.utility.billing.enums.Role;
import com.utility.billing.enums.UserStatus;
import com.utility.billing.exception.DuplicateResourceException;
import com.utility.billing.repository.CustomerRepository;
import com.utility.billing.repository.UserRepository;
import com.utility.billing.security.JwtTokenProvider;
import com.utility.billing.service.AuthService;
import com.utility.billing.service.CustomerProfileLinker;
import com.utility.billing.service.EmailService;
import com.utility.billing.util.PhoneUtils;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication service handling user registration and JWT login.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final EmailService emailService;
    private final SimpleIdGenerator idGenerator;
    private final CustomerProfileLinker customerProfileLinker;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());

        // Check for duplicate email or national ID before creating account
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }
        if (customerRepository.existsByNationalId(request.getNationalId())) {
            throw new DuplicateResourceException(
                    "Customer with national ID already exists: " + request.getNationalId());
        }
        customerRepository.findByEmail(request.getEmail()).ifPresent(existing -> {
            if (!existing.getNationalId().equals(request.getNationalId())) {
                throw new DuplicateResourceException(
                        "Email is already registered to a customer with a different national ID");
            }
        });

        User user = User.builder()
                .id(idGenerator.nextUserId())
                .fullName(request.getFullName())
                .email(request.getEmail())
                .countryCode(PhoneUtils.resolveCountryCode(request.getCountryCode()))
                .phoneNumber(request.getPhoneNumber())
                .password(passwordEncoder.encode(request.getPassword()))
                .status(UserStatus.ACTIVE)
                .role(Role.ROLE_CUSTOMER)
                .build();

        user = userRepository.save(user);

        // Auto-create customer profile with real national ID (enables bills + notifications)
        customerProfileLinker.linkCustomerProfileIfNeeded(
                user, request.getNationalId(), request.getAddress());

        // Send welcome email to newly registered customer
        emailService.sendWelcomeEmail(user.getEmail(), user.getFullName());

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtTokenProvider.generateToken(userDetails);

        log.info("User registered successfully: {}", user.getEmail());
        return buildAuthResponse(token, user);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());

        // Authenticate credentials via Spring Security
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new DuplicateResourceException("User not found"));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtTokenProvider.generateToken(userDetails);

        log.info("Login successful for: {}", user.getEmail());
        return buildAuthResponse(token, user);
    }

    private AuthResponse buildAuthResponse(String token, User user) {
        return AuthResponse.builder()
                .token(token)
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .countryCode(user.getCountryCode())
                .phoneNumber(user.getPhoneNumber())
                .fullPhone(PhoneUtils.formatFullPhone(user.getCountryCode(), user.getPhoneNumber()))
                .status(user.getStatus())
                .role(user.getRole())
                .build();
    }
}
