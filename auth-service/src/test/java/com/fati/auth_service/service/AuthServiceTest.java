package com.fati.auth_service.service;

import com.fati.auth_service.dto.LoginRequest;
import com.fati.auth_service.entity.Role;
import com.fati.auth_service.entity.User;
import com.fati.auth_service.exception.InvalidCredentialsException;
import com.fati.auth_service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtEncoder jwtEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtEncoder, 60L);
    }

    private User user() {
        User user = new User();
        user.setId(10L);
        user.setEmail("fati@test.com");
        user.setPasswordHash("hashed-password");
        user.setRole(Role.CUSTOMER);
        return user;
    }

    @Test
    void login_returnsToken_whenCredentialsAreCorrect() {
        when(userRepository.findByEmail("fati@test.com")).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("TestPass123!", "hashed-password")).thenReturn(true);
        Jwt fakeJwt = Jwt.withTokenValue("fake.token.value")
                .header("alg", "HS256")
                .claim("sub", "10")
                .build();
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(fakeJwt);

        var response = authService.login(new LoginRequest("fati@test.com", "TestPass123!"));

        assertNotNull(response);

        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(captor.capture());
        var claims = captor.getValue().getClaims();
        assertEquals("10", claims.getSubject());
        assertEquals("fati@test.com", claims.getClaimAsString("email"));
        assertEquals("CUSTOMER", claims.getClaimAsString("role"));
    }

    @Test
    void login_throwsInvalidCredentials_whenEmailDoesNotExist() {
        when(userRepository.findByEmail("nobody@test.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("nobody@test.com", "TestPass123!")));

        verifyNoInteractions(passwordEncoder, jwtEncoder);
    }

    @Test
    void login_throwsInvalidCredentials_whenPasswordIsWrong() {
        when(userRepository.findByEmail("fati@test.com")).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("WrongPassword", "hashed-password")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("fati@test.com", "WrongPassword")));

        verify(jwtEncoder, never()).encode(any(JwtEncoderParameters.class));
    }

    @Test
    void login_trimsAndLowercasesTheEmail_beforeLookingItUp() {
        when(userRepository.findByEmail("fati@test.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("  Fati@Test.COM  ", "TestPass123!")));

        verify(userRepository).findByEmail("fati@test.com");
    }
}
