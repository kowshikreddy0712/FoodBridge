package com.foodbridge.auth;

import java.time.Clock;
import java.time.Instant;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodbridge.auth.AuthDtos.AuthResponse;
import com.foodbridge.auth.AuthDtos.LoginRequest;
import com.foodbridge.auth.AuthDtos.OrganizationSummary;
import com.foodbridge.auth.AuthDtos.RegisterRequest;
import com.foodbridge.auth.AuthDtos.UserProfileResponse;
import com.foodbridge.common.config.JwtService;
import com.foodbridge.common.exception.ApiException;
import com.foodbridge.organization.Organization;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;

    public AuthService(
        UserRepository userRepository,
        OrganizationRepository organizationRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.role() == UserRole.ADMIN) {
            throw ApiException.forbidden("Admin accounts cannot be self-registered");
        }
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw ApiException.conflict("EMAIL_ALREADY_EXISTS", "An account with this email already exists");
        }

        Instant now = clock.instant();
        Organization org = resolveOrganizationForRegistration(request, now);
        Long orgId = org != null ? org.getId() : null;

        User user = new User(
            request.name().trim(),
            normalizedEmail,
            passwordEncoder.encode(request.password()),
            request.role(),
            orgId,
            now
        );
        user = userRepository.save(user);

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer", toProfile(user, org));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }
        if (!user.isActive()) {
            throw ApiException.forbidden("User account is disabled");
        }

        Organization org = user.getOrganizationId() != null
            ? organizationRepository.findById(user.getOrganizationId()).orElse(null)
            : null;

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer", toProfile(user, org));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("User not found"));
        Organization org = user.getOrganizationId() != null
            ? organizationRepository.findById(user.getOrganizationId()).orElse(null)
            : null;
        return toProfile(user, org);
    }

    private Organization resolveOrganizationForRegistration(RegisterRequest request, Instant now) {
        if (request.role() == UserRole.VOLUNTEER) {
            return null;
        }
        OrganizationType expectedType = request.role() == UserRole.DONOR
            ? OrganizationType.DONOR_ORG
            : OrganizationType.RECIPIENT_ORG;

        if (request.organizationId() != null) {
            Organization existing = organizationRepository.findById(request.organizationId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
            if (existing.getType() != expectedType) {
                throw ApiException.badRequest("ORGANIZATION_TYPE_MISMATCH",
                    "Organization type does not match user role " + request.role());
            }
            return existing;
        }

        if (request.organizationName() == null || request.organizationName().isBlank()) {
            throw ApiException.badRequest("ORGANIZATION_REQUIRED",
                "Provide organizationName or organizationId for " + request.role() + " registration");
        }

        Organization created = new Organization(
            request.organizationName().trim(),
            expectedType,
            request.serviceArea(),
            request.contactInfo(),
            now
        );
        return organizationRepository.save(created);
    }

    private UserProfileResponse toProfile(User user, Organization org) {
        OrganizationSummary orgSummary = org == null ? null : new OrganizationSummary(
            org.getId(),
            org.getName(),
            org.getType().name(),
            org.getVerificationStatus(),
            org.getServiceArea()
        );
        return new UserProfileResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole(),
            user.getStatus(),
            orgSummary,
            user.getCreatedAt()
        );
    }
}
