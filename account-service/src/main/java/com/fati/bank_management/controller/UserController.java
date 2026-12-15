package com.fati.bank_management.controller;

import com.fati.bank_management.dto.CreateUserRequest;
import com.fati.bank_management.dto.PatchUserRequest;
import com.fati.bank_management.dto.UpdateUserRequest;
import com.fati.bank_management.dto.UserResponse;
import com.fati.bank_management.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Sign up and manage your own profile")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    private Long currentUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    @PostMapping
    @Operation(summary = "Sign up (open to everyone)")
    @ApiResponse(responseCode = "201", description = "User created")
    @ApiResponse(responseCode = "400", description = "Invalid request data")
    @ApiResponse(responseCode = "409", description = "Email already in use")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse created = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/me")
    @Operation(summary = "Get my profile")
    public UserResponse getMe(@AuthenticationPrincipal Jwt jwt) {
        return userService.getUser(currentUserId(jwt));
    }

    @PutMapping("/me")
    @Operation(summary = "Replace my name and email")
    @ApiResponse(responseCode = "409", description = "Email already in use")
    public UserResponse updateMe(@AuthenticationPrincipal Jwt jwt,
                                 @Valid @RequestBody UpdateUserRequest request) {
        return userService.updateUser(currentUserId(jwt), request);
    }

    @PatchMapping("/me")
    @Operation(summary = "Change only the fields I send")
    @ApiResponse(responseCode = "409", description = "Email already in use")
    public UserResponse patchMe(@AuthenticationPrincipal Jwt jwt,
                                @Valid @RequestBody PatchUserRequest request) {
        return userService.patchUser(currentUserId(jwt), request);
    }
}