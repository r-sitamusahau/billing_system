package com.utility.billing.service.impl;

import com.utility.billing.dto.request.CustomerRequest;
import com.utility.billing.dto.response.BillResponse;
import com.utility.billing.dto.response.CustomerResponse;
import com.utility.billing.dto.response.MeterResponse;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.entity.Customer;
import com.utility.billing.entity.User;
import com.utility.billing.enums.CustomerStatus;
import com.utility.billing.exception.DuplicateResourceException;
import com.utility.billing.exception.ResourceNotFoundException;
import com.utility.billing.mapper.BillMapper;
import com.utility.billing.mapper.CustomerMapper;
import com.utility.billing.mapper.MeterMapper;
import com.utility.billing.repository.BillRepository;
import com.utility.billing.repository.CustomerRepository;
import com.utility.billing.repository.MeterRepository;
import com.utility.billing.repository.UserRepository;
import com.utility.billing.service.CustomerService;
import com.utility.billing.service.EmailService;
import com.utility.billing.util.PaginationUtil;
import com.utility.billing.util.PhoneUtils;
import com.utility.billing.util.SimpleIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * Customer management service with duplicate prevention and welcome email.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final MeterRepository meterRepository;
    private final BillRepository billRepository;
    private final CustomerMapper customerMapper;
    private final MeterMapper meterMapper;
    private final BillMapper billMapper;
    private final EmailService emailService;
    private final SimpleIdGenerator idGenerator;

    @Override
    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        log.info("Creating customer: {}", request.getNationalId());

        // Prevent duplicate customer registration by national ID or email
        if (customerRepository.existsByNationalId(request.getNationalId())) {
            throw new DuplicateResourceException("Customer with national ID already exists: " + request.getNationalId());
        }
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Customer with email already exists: " + request.getEmail());
        }

        Customer customer = customerMapper.toEntity(request);
        customer.setId(idGenerator.nextCustomerId());
        customer.setCountryCode(PhoneUtils.resolveCountryCode(request.getCountryCode()));
        if (request.getLinkedUserId() != null) {
            User linkedUser = userRepository.findById(request.getLinkedUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Linked user not found"));
            customer.setLinkedUser(linkedUser);
        }
        Customer saved = customerRepository.save(customer);

        // Send welcome email to new customer
        emailService.sendWelcomeEmail(saved.getEmail(), saved.getFullName());

        log.info("Customer created: {}", saved.getId());
        return toCustomerResponse(saved);
    }

    @Override
    public PageResponse<CustomerResponse> findAll(int page, int size, String sortBy, String sortDir) {
        log.info("Listing customers");
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(customerRepository.findAll(pageable).map(this::toCustomerResponse));
    }

    @Override
    public CustomerResponse findById(String id) {
        log.info("Finding customer: {}", id);
        return toCustomerResponse(getCustomer(id));
    }

    @Override
    @Transactional
    public CustomerResponse update(String id, CustomerRequest request) {
        log.info("Updating customer: {}", id);
        Customer customer = getCustomer(id);
        customerMapper.updateEntity(request, customer);
        customer.setCountryCode(PhoneUtils.resolveCountryCode(request.getCountryCode()));
        if (request.getLinkedUserId() != null) {
            User linkedUser = userRepository.findById(request.getLinkedUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Linked user not found"));
            customer.setLinkedUser(linkedUser);
        }
        return toCustomerResponse(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public void delete(String id) {
        log.info("Soft deleting customer: {}", id);
        Customer customer = getCustomer(id);
        customer.setStatus(CustomerStatus.INACTIVE);
        customerRepository.save(customer);
    }

    @Override
    public PageResponse<CustomerResponse> search(String query, int page, int size, String sortBy, String sortDir) {
        log.info("Searching customers: {}", query);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(customerRepository.search(query, pageable).map(this::toCustomerResponse));
    }

    @Override
    public PageResponse<MeterResponse> getMeters(String customerId, int page, int size, String sortBy, String sortDir) {
        log.info("Getting meters for customer: {}", customerId);
        getCustomer(customerId);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(meterRepository.findByCustomerId(customerId, pageable).map(meterMapper::toResponse));
    }

    @Override
    public PageResponse<BillResponse> getBills(String customerId, int page, int size, String sortBy, String sortDir) {
        log.info("Getting bills for customer: {}", customerId);
        getCustomer(customerId);
        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDir);
        return PageResponse.from(billRepository.findByCustomerId(customerId, pageable).map(billMapper::toResponse));
    }

    private Customer getCustomer(String id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));
    }

    private CustomerResponse toCustomerResponse(Customer customer) {
        CustomerResponse response = customerMapper.toResponse(customer);
        response.setFullPhone(PhoneUtils.formatFullPhone(customer.getCountryCode(), customer.getPhoneNumber()));
        return response;
    }
}
