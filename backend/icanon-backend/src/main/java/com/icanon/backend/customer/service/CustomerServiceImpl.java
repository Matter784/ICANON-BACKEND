package com.icanon.backend.customer.service;

import com.icanon.backend.common.custom_exception.UserNotFoundException;
import com.icanon.backend.customer.dto.CustomerDto;
import com.icanon.backend.customer.dto.CustomerRequest;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.customer.mapper.CustomerMapper;
import com.icanon.backend.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepo;
    private final CustomerMapper mapper;

    @Override
    public CustomerDto me(Authentication auth) {
        log.debug("Customer {} pinged", auth.getName());
        return customerRepo.findById(UUID.fromString(auth.getName()))
                .map(mapper::toDto)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    @Override
    public CustomerDto update(Authentication auth, CustomerRequest request) {
        log.debug("Customer {} updating", auth.getName());
        Customer customer = customerRepo.findById(UUID.fromString(auth.getName()))
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        if (!customer.getName().equals(request.name())) customer.setName(request.name());
        if (!customer.getSurname().equals(request.surname())) customer.setSurname(request.surname());
        if (!customer.getCellphone().equals(request.cellphone())) customer.setCellphone(request.cellphone());

        customerRepo.save(customer);
        return mapper.toDto(customer);
    }

    @Override
    public void delete(Authentication auth) {
        log.debug("Customer {} deleting", auth.getName());

        UUID uuid = UUID.fromString(auth.getName());

        if (!customerRepo.existsById(uuid)) throw new UserNotFoundException("User not found");

        customerRepo.deleteById(uuid);

        log.debug("Customer {} deleted", auth.getName());
    }
}
