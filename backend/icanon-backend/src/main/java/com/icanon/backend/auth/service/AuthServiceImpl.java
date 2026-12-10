package com.icanon.backend.auth.service;

import com.icanon.backend.auth.dto.LoginRequest;
import com.icanon.backend.auth.dto.LoginResponse;
import com.icanon.backend.auth.dto.SignupRequest;
import com.icanon.backend.auth.dto.User;
import com.icanon.backend.auth.mapper.AuthMapper;
import com.icanon.backend.common.custom_exception.AccessDeniedException;
import com.icanon.backend.common.custom_exception.BadCredentialsException;
import com.icanon.backend.common.custom_exception.NotFoundException;
import com.icanon.backend.common.custom_exception.UserAlreadyExistsException;
import com.icanon.backend.config.jwt.JwtService;
import com.icanon.backend.customer.entity.Customer;
import com.icanon.backend.customer.entity.Role;
import com.icanon.backend.customer.repository.CustomerRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final CustomerRepository userRepo;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthMapper mapper;

    @Value("${frontend.admin}")
    private String frontendAdmin;

    @Override
    public User me(Authentication auth) {
        return userRepo.findById(UUID.fromString(auth.getName()))
                .map(user -> new User(user.getName(), user.getSurname(), user.getEmail(), user.getCellphone()))
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Override
    public LoginResponse login(LoginRequest request, HttpServletRequest req) {
        log.info("Login request received");
        Customer user = userRepo.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        // Origin is absent on non-browser requests: compare null-safely.
        if (Objects.equals(req.getHeader("Origin"), frontendAdmin) && user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Access Denied");
        }

        String token = jwtService.generateToken(user.getEmail(), user.getId(), user.getRole().name());
        log.info("{} Token has been generated", request.email());

        return LoginResponse.builder()
                .token(token)
                .user(new User(user.getName(), user.getSurname(), user.getEmail(), user.getCellphone()))
                .build();
    }

    @Override
    public LoginResponse register(SignupRequest request, HttpServletRequest req) {
        log.info("{} Signup request received", request.email());

        if (userRepo.existsByEmail(request.email())) throw new UserAlreadyExistsException("Username already exists");

        Customer user = Customer.builder()
                .name(request.name())
                .surname(request.surname())
                .email(request.email())
                .cellphone(request.cellphone())
                .role(Role.CUSTOMER)
                .password(passwordEncoder.encode(request.password()))
                .build();

        if (Objects.equals(req.getHeader("Origin"), frontendAdmin)) user.setRole(Role.ADMIN);
        user = userRepo.save(user);

        String token = jwtService.generateToken(user.getEmail(), user.getId(), user.getRole().name());
        log.info("{} Token has been generated", request.email());

        return mapper.toLoginResponse(token, user);
    }

    // TODO: Vutlhari
    @Override
    public void logout() {

    }
}
