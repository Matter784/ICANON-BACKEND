package com.icanon.backend.auth.mapper;

import com.icanon.backend.auth.dto.LoginResponse;
import com.icanon.backend.auth.dto.User;
import com.icanon.backend.customer.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AuthMapper {

    @Mapping(target = "token", source = "token")
    @Mapping(target = "user", source = "customer")
    LoginResponse toLoginResponse(String token, Customer customer);

    User toUser(Customer customer);
}
