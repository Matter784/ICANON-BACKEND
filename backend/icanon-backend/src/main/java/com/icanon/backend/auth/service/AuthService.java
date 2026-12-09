package com.icanon.backend.auth.service;

import com.icanon.backend.auth.dto.LoginRequest;
import com.icanon.backend.auth.dto.LoginResponse;
import com.icanon.backend.auth.dto.SignupRequest;
import com.icanon.backend.auth.dto.User;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public interface AuthService {
    User me(Authentication auth);

    LoginResponse login(LoginRequest Loginrequest, HttpServletRequest request);

    LoginResponse register(SignupRequest request, HttpServletRequest req);

    void logout();
}
