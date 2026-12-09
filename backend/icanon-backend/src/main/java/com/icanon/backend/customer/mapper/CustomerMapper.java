package com.icanon.backend.customer.mapper;

import com.icanon.backend.customer.dto.CustomerDto;
import com.icanon.backend.customer.entity.Customer;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    CustomerDto toDto(Customer customer);

    Customer toEntity(CustomerDto customerDto);
}
