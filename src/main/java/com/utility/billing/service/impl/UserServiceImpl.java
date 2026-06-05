package com.utility.billing.service.impl;

import com.utility.billing.dto.request.UserRequest;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.UserResponse;
import com.utility.billing.entity.User;
import com.utility.billing.enums.Role;
import com.utility.billing.enums.UserStatus;
import com.utility.billing.exception.BusinessRuleViolationException;
import com.utility.billing.exception.DuplicateResourceException;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.mapper.UserMapper;
import com.utility.billing.repository.UserRepository;
import com.utility.billing.service.CustomerProfileLinker;
import com.utility.billing.service.EmailService;
import com.utility.billing.service.UserService;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.PhoneUtils;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * User management service implementation for admin operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final SimpleIdGenerator idGenerator;
    private final EmailService emailService;
    private final CustomerProfileLinker customerProfileLinker;

    @Override
    @Transactional
    public UserResponse create(UserRequest request) {
        log.info("Creating user: {}", request.getEmail());

        // Only the seeded admin exists; admins cannot create other admins
        if (request.getRole() == Role.ROLE_ADMIN) {
            throw new BusinessRuleViolationException("Administrators cannot create other admin accounts");
        }

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BusinessRuleViolationException("Password is required when creating a user account");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists: " + request.getEmail());
        }

        String plainPassword = request.getPassword();
        User user = userMapper.toEntity(request);
        user.setId(idGenerator.nextUserId());
        user.setCountryCode(PhoneUtils.resolveCountryCode(request.getCountryCode()));
        user.setPassword(passwordEncoder.encode(plainPassword));
        User saved = userRepository.save(user);

        customerProfileLinker.linkCustomerProfileIfNeeded(saved);
        emailService.sendAccountCredentialsEmail(
                saved.getEmail(),
                saved.getFullName(),
                saved.getEmail(),
                plainPassword,
                formatRoleLabel(saved.getRole()));

        log.info("User created: {}", saved.getId());
        return toUserResponse(saved);
    }

    @Override
    public PageResponse<UserResponse> findAll(int page, int size, String sortBy, String sortDir) {
        log.info("Listing users page={}, size={}", page, size);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        Page<UserResponse> result = userRepository.findAll(pageable).map(this::toUserResponse);
        return PageResponse.from(result);
    }

    @Override
    public UserResponse findById(String id) {
        log.info("Finding user by id: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        return toUserResponse(user);
    }

    @Override
    @Transactional
    public UserResponse update(String id, UserRequest request) {
        log.info("Updating user: {}", id);
        if (request.getRole() == Role.ROLE_ADMIN) {
            throw new BusinessRuleViolationException("Cannot assign admin role to a user");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        if (user.getRole() == Role.ROLE_ADMIN) {
            throw new BusinessRuleViolationException("The system administrator account cannot be modified via this endpoint");
        }
        userMapper.updateEntity(request, user);
        user.setCountryCode(PhoneUtils.resolveCountryCode(request.getCountryCode()));
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        return toUserResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public void delete(String id) {
        log.info("Soft deleting user: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setStatus(UserStatus.INACTIVE);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public UserResponse activate(String id) {
        log.info("Activating user: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setStatus(UserStatus.ACTIVE);
        return toUserResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse deactivate(String id) {
        log.info("Deactivating user: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setStatus(UserStatus.INACTIVE);
        return toUserResponse(userRepository.save(user));
    }

    @Override
    public PageResponse<UserResponse> search(String query, int page, int size, String sortBy, String sortDir) {
        log.info("Searching users with query: {}", query);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        Page<UserResponse> result = userRepository.search(query, pageable).map(this::toUserResponse);
        return PageResponse.from(result);
    }

    private UserResponse toUserResponse(User user) {
        UserResponse response = userMapper.toResponse(user);
        response.setFullPhone(PhoneUtils.formatFullPhone(user.getCountryCode(), user.getPhoneNumber()));
        return response;
    }

    private String formatRoleLabel(Role role) {
        return role.name().replace("ROLE_", "");
    }
}
