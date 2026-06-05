package com.utility.billing.service;

import com.utility.billing.dto.request.UserRequest;
import com.utility.billing.dto.response.PageResponse;
import com.utility.billing.dto.response.UserResponse;


/**
 * Service interface for system user management.
 */
public interface UserService {

    UserResponse create(UserRequest request);

    PageResponse<UserResponse> findAll(int page, int size, String sortBy, String sortDir);

    UserResponse findById(String id);

    UserResponse update(String id, UserRequest request);

    void delete(String id);

    UserResponse activate(String id);

    UserResponse deactivate(String id);

    PageResponse<UserResponse> search(String query, int page, int size, String sortBy, String sortDir);
}
