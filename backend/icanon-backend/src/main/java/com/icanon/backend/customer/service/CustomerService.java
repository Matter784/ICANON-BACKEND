package com.icanon.backend.customer.service;

import com.icanon.backend.customer.dto.CustomerDto;
import com.icanon.backend.customer.dto.CustomerRequest;
import org.springframework.security.core.Authentication;

public interface CustomerService {

    CustomerDto me(Authentication auth);

    CustomerDto update(Authentication auth, CustomerRequest request);

    void delete (Authentication auth);
}
