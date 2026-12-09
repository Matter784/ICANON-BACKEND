package com.icanon.backend.auth.controller;

import com.icanon.backend.auth.dto.LoginRequest;
import com.icanon.backend.auth.dto.LoginResponse;
import com.icanon.backend.auth.dto.SignupRequest;
import com.icanon.backend.auth.dto.User;
import com.icanon.backend.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@Tag(name = "Auth")
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/me")
    @Operation(summary = "get user")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "User returned",
                    content = @Content(schema = @Schema(implementation = User.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    ref = "#/components/schemas/ErrorResponse"
            )
    })
    public ResponseEntity<User> getMe(Authentication auth) {
        log.info("{} pinged", auth.getName());
        return ResponseEntity.ok(authService.me(auth));
    }

    @PostMapping("/register")
    @Operation(summary = "register account")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "account created",
                    content = @Content(schema = @Schema(implementation = LoginResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "User already exists",
                    ref = "#/components/schemas/ErrorResponse"
            )
    })
    public ResponseEntity<LoginResponse> register(
            @Valid @RequestBody SignupRequest request, HttpServletRequest req
    ) {

        log.debug("{} registration attempt", request.email());

        LoginResponse response = authService.register(request, req);

        log.info("{} successfully registered an account", request.email());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    @Operation(summary = "Login")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    content = @Content(schema = @Schema(implementation = LoginResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    ref = "#/components/schemas/ErrorResponse"
            )
    })
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest req
    ) {

        log.debug("{} login attempt", request.email());

        LoginResponse response = authService.login(request, req);

        log.info("{} has successfully logged in", request.email());
        return ResponseEntity.ok(response);
    }
}
