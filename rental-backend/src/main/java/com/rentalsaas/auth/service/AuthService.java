package com.rentalsaas.auth.service;

import com.rentalsaas.auth.dto.LoginRequest;
import com.rentalsaas.auth.dto.RefreshTokenRequest;
import com.rentalsaas.auth.dto.RegisterRequest;
import com.rentalsaas.auth.dto.TokenResponse;
import com.rentalsaas.auth.entity.RefreshToken;
import com.rentalsaas.auth.entity.Role;
import com.rentalsaas.auth.entity.User;
import com.rentalsaas.auth.repository.RefreshTokenRepository;
import com.rentalsaas.auth.repository.UserRepository;
import com.rentalsaas.common.exception.BusinessException;
import com.rentalsaas.common.exception.ConflictException;
import com.rentalsaas.config.AppConfig;
import com.rentalsaas.organization.entity.Organization;
import com.rentalsaas.organization.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final OrganizationService organizationService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final AppConfig appConfig;

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email already registered");
        }

        // Create organization
        Organization organization = organizationService.createOrganization(
                request.getOrganizationName()
        );

        // Create user as OWNER
        User user = User.builder()
                .organization(organization)
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phone(request.getPhone())
                .role(Role.OWNER)
                .isActive(true)
                .emailVerified(false)
                .build();

        user = userRepository.save(user);
        log.info("Registered user: {} for organization: {}", user.getEmail(), organization.getName());

        // Generate tokens
        return generateTokenResponse(user, organization);
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        // Authenticate user
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = (User) authentication.getPrincipal();
        
        // Update last login
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("User logged in: {}", user.getEmail());

        // Generate tokens
        return generateTokenResponse(user, user.getOrganization());
    }

    @Transactional
    public TokenResponse refreshToken(RefreshTokenRequest request) {
        // Find and validate refresh token
        RefreshToken refreshToken = refreshTokenRepository
                .findValidToken(request.getRefreshToken(), LocalDateTime.now())
                .orElseThrow(() -> new BusinessException("INVALID_TOKEN", "Invalid or expired refresh token"));

        User user = refreshToken.getUser();
        
        // Revoke old token
        refreshToken.setRevokedAt(LocalDateTime.now());
        refreshTokenRepository.save(refreshToken);

        log.info("Refreshed token for user: {}", user.getEmail());

        // Generate new tokens
        return generateTokenResponse(user, user.getOrganization());
    }

    @Transactional
    public void logout(UUID userId) {
        // Revoke all refresh tokens for the user
        refreshTokenRepository.revokeAllUserTokens(userId, LocalDateTime.now());
        log.info("User logged out: {}", userId);
    }

    private TokenResponse generateTokenResponse(User user, Organization organization) {
        // Generate JWT access token
        String accessToken = jwtService.generateToken(user);
        
        // Generate refresh token
        String refreshTokenString = UUID.randomUUID().toString();
        
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(refreshTokenString)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .build();
        
        refreshTokenRepository.save(refreshToken);

        return TokenResponse.builder()
                .user(TokenResponse.UserDTO.builder()
                        .id(user.getId())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .email(user.getEmail())
                        .phone(user.getPhone())
                        .role(user.getRole().name())
                        .build())
                .organization(TokenResponse.OrganizationDTO.builder()
                        .id(organization.getId())
                        .name(organization.getName())
                        .slug(organization.getSlug())
                        .trialEndsAt(organization.getTrialEndsAt())
                        .build())
                .accessToken(accessToken)
                .refreshToken(refreshTokenString)
                .expiresIn(appConfig.getJwt().getExpiration() / 1000)
                .build();
    }
}