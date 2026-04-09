package com.financeassistant.auth;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.financeassistant.auth.dto.LoginRequest;
import com.financeassistant.auth.dto.RefreshRequest;
import com.financeassistant.auth.dto.RegisterRequest;
import com.financeassistant.shared.exception.DuplicateResourceException;
import com.financeassistant.shared.exception.UnauthorizedException;
import com.financeassistant.user.User;
import com.financeassistant.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_newEmail_savesUserAndReturnsTokens() {
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("pass")).thenReturn("hashed");
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateAccessToken(any())).thenReturn("access");
        when(jwtService.generateRefreshToken(any())).thenReturn("refresh");

        var result = authService.register(
                new RegisterRequest("new@example.com", "pass", "New User"));

        assertThat(result.accessToken()).isEqualTo("access");
        assertThat(result.refreshToken()).isEqualTo("refresh");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateEmail_throwsDuplicateResourceException() {
        when(userRepository.existsByEmail("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("dup@example.com", "pass", "User")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("dup@example.com");
    }

    @Test
    void login_validCredentials_returnsTokens() {
        User user = User.builder()
                .email("user@example.com")
                .passwordHash("hashed")
                .displayName("User")
                .build();

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("access");
        when(jwtService.generateRefreshToken(user)).thenReturn("refresh");

        var result = authService.login(new LoginRequest("user@example.com", "pass"));

        assertThat(result.accessToken()).isEqualTo("access");
    }

    @Test
    void login_badCredentials_throwsSpringBadCredentials() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("x@x.com", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_validRefreshToken_returnsNewTokens() {
        java.util.UUID userId = java.util.UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .email("r@r.com")
                .passwordHash("h")
                .displayName("R")
                .build();

        when(jwtService.isTokenValid("rt")).thenReturn(true);
        when(jwtService.isRefreshToken("rt")).thenReturn(true);
        when(jwtService.extractUserId("rt")).thenReturn(userId.toString());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("new-access");
        when(jwtService.generateRefreshToken(user)).thenReturn("new-refresh");

        var result = authService.refresh(new RefreshRequest("rt"));

        assertThat(result.accessToken()).isEqualTo("new-access");
    }

    @Test
    void refresh_accessTokenPassedAsRefresh_throwsUnauthorized() {
        when(jwtService.isTokenValid("at")).thenReturn(true);
        when(jwtService.isRefreshToken("at")).thenReturn(false);

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest("at")))
                .isInstanceOf(UnauthorizedException.class);
    }
}
