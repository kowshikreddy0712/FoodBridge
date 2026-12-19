package com.foodbridge.auth;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.foodbridge.auth.dto.AuthResponse;
import com.foodbridge.auth.dto.LoginRequest;
import com.foodbridge.auth.dto.RefreshRequest;
import com.foodbridge.auth.dto.RegisterRequest;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.notification.OutboxWriter;
import com.foodbridge.organization.MembershipRole;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationMemberEntity;
import com.foodbridge.organization.OrganizationMemberId;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import com.foodbridge.pickup.VolunteerProfileController;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final FoodBridgeProperties properties;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final VolunteerProfileController volunteerProfileController;
    private final Clock clock;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.role() == UserRole.ADMIN) {
            throw ApiException.forbidden("ADMIN_REGISTRATION_FORBIDDEN",
                "Admin accounts cannot be self-registered");
        }
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_ALREADY_EXISTS",
                "An account with this email already exists");
        }
        if ((request.role() == UserRole.DONOR || request.role() == UserRole.RECIPIENT)
            && (request.organizationName() == null || request.organizationName().isBlank())) {
            throw ApiException.badRequest("ORGANIZATION_NAME_REQUIRED",
                "Organization name is required for donor and recipient registration");
        }

        Instant now = clock.instant();
        UserEntity user = new UserEntity();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        user = userRepository.save(user);

        AuthResponse.OrganizationSummaryDto orgSummary = null;
        if (request.role() == UserRole.DONOR || request.role() == UserRole.RECIPIENT) {
            OrganizationEntity org = new OrganizationEntity();
            org.setName(request.organizationName().trim());
            org.setType(request.role() == UserRole.DONOR
                ? OrganizationType.DONOR_ORG : OrganizationType.RECIPIENT_ORG);
            org.setVerificationStatus(VerificationStatus.PENDING);
            org.setServiceArea(trimOrNull(request.serviceArea()));
            org.setContact(trimOrNull(request.contact()));
            org.setCreatedAt(now);
            org.setUpdatedAt(now);
            org = organizationRepository.save(org);

            OrganizationMemberEntity member = new OrganizationMemberEntity();
            member.setId(new OrganizationMemberId(org.getId(), user.getId()));
            member.setMembershipRole(MembershipRole.OWNER);
            member.setCreatedAt(now);
            memberRepository.save(member);

            domainEventWriter.record("ORGANIZATION", String.valueOf(org.getId()), user.getId(),
                null, VerificationStatus.PENDING.name(),
                Map.of("name", org.getName(), "type", org.getType().name()));

            List<Long> adminIds = userRepository.findByRoleAndStatusOrderByNameAsc(UserRole.ADMIN, UserStatus.ACTIVE)
                .stream().map(UserEntity::getId).toList();
            outboxWriter.enqueue(
                "ORG_PENDING:" + org.getId(),
                "ORGANIZATION_VERIFICATION_REQUESTED",
                adminIds,
                "New organization awaiting verification",
                org.getName() + " (" + org.getType() + ") registered and awaits approval.",
                Map.of("organizationId", org.getId())
            );

            orgSummary = toOrgSummary(org, MembershipRole.OWNER);
        }

        domainEventWriter.record("USER", String.valueOf(user.getId()), user.getId(),
            null, UserStatus.ACTIVE.name(), Map.of("role", user.getRole().name()));

        if (user.getRole() == UserRole.VOLUNTEER) {
            volunteerProfileController.getOrCreateProfile(user.getId());
        }

        return issueTokens(user, orgSummary);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        UserEntity user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password"));

        Instant now = clock.instant();
        if (user.getStatus() == UserStatus.DISABLED) {
            throw ApiException.forbidden("ACCOUNT_DISABLED", "User account is disabled");
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED",
                "Account temporarily locked due to repeated failed logins");
        }
        if (user.getStatus() == UserStatus.LOCKED && (user.getLockedUntil() == null || !user.getLockedUntil().isAfter(now))) {
            user.setStatus(UserStatus.ACTIVE);
            user.setFailedLoginCount(0);
            user.setLockedUntil(null);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int failures = user.getFailedLoginCount() + 1;
            user.setFailedLoginCount(failures);
            if (failures >= properties.getSecurity().getMaxFailedLogins()) {
                user.setStatus(UserStatus.LOCKED);
                user.setLockedUntil(now.plusSeconds(properties.getSecurity().getLockoutMinutes() * 60L));
            }
            user.setUpdatedAt(now);
            userRepository.save(user);
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password");
        }

        if (user.getFailedLoginCount() > 0 || user.getLockedUntil() != null) {
            user.setFailedLoginCount(0);
            user.setLockedUntil(null);
            user.setUpdatedAt(now);
            userRepository.save(user);
        }

        return issueTokens(user, loadOrgSummary(user.getId()));
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        Instant now = clock.instant();
        String tokenHash = jwtService.sha256Hex(request.refreshToken());
        RefreshTokenEntity existing = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Invalid refresh token"));

        if (existing.getRevokedAt() != null || existing.getExpiresAt().isBefore(now)) {
            throw ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Refresh token expired or revoked");
        }

        UserEntity user = userRepository.findById(existing.getUserId())
            .orElseThrow(() -> ApiException.unauthorized("INVALID_REFRESH_TOKEN", "User not found"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.forbidden("ACCOUNT_INACTIVE", "Account is not active");
        }

        String newRawRefresh = jwtService.generateRefreshToken();
        String newHash = jwtService.sha256Hex(newRawRefresh);
        existing.setRevokedAt(now);
        existing.setReplacedByTokenHash(newHash);
        refreshTokenRepository.save(existing);

        RefreshTokenEntity replacement = new RefreshTokenEntity();
        replacement.setUserId(user.getId());
        replacement.setTokenHash(newHash);
        replacement.setExpiresAt(now.plusSeconds(properties.getJwt().getRefreshTokenDays() * 86400L));
        replacement.setCreatedAt(now);
        refreshTokenRepository.save(replacement);

        String accessToken = jwtService.issueAccessToken(user);
        return new AuthResponse(
            accessToken,
            newRawRefresh,
            "Bearer",
            properties.getJwt().getAccessTokenMinutes() * 60L,
            toUserDto(user),
            loadOrgSummary(user.getId())
        );
    }

    @Transactional
    public void logout(RefreshRequest request) {
        if (request == null || request.refreshToken() == null || request.refreshToken().isBlank()) {
            return;
        }
        String hash = jwtService.sha256Hex(request.refreshToken());
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(clock.instant());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional(readOnly = true)
    public AuthResponse me(AuthenticatedUser principal) {
        UserEntity user = userRepository.findById(principal.userId())
            .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "User not found"));
        return new AuthResponse(
            null,
            null,
            "Bearer",
            properties.getJwt().getAccessTokenMinutes() * 60L,
            toUserDto(user),
            loadOrgSummary(user.getId())
        );
    }

    private AuthResponse issueTokens(UserEntity user, AuthResponse.OrganizationSummaryDto orgSummary) {
        Instant now = clock.instant();
        String accessToken = jwtService.issueAccessToken(user);
        String rawRefresh = jwtService.generateRefreshToken();

        RefreshTokenEntity refresh = new RefreshTokenEntity();
        refresh.setUserId(user.getId());
        refresh.setTokenHash(jwtService.sha256Hex(rawRefresh));
        refresh.setExpiresAt(now.plusSeconds(properties.getJwt().getRefreshTokenDays() * 86400L));
        refresh.setCreatedAt(now);
        refreshTokenRepository.save(refresh);

        return new AuthResponse(
            accessToken,
            rawRefresh,
            "Bearer",
            properties.getJwt().getAccessTokenMinutes() * 60L,
            toUserDto(user),
            orgSummary
        );
    }

    private AuthResponse.OrganizationSummaryDto loadOrgSummary(Long userId) {
        return memberRepository.findFirstByIdUserId(userId)
            .flatMap(member -> organizationRepository.findById(member.getId().getOrgId())
                .map(org -> toOrgSummary(org, member.getMembershipRole())))
            .orElse(null);
    }

    private AuthResponse.UserDto toUserDto(UserEntity user) {
        return new AuthResponse.UserDto(user.getId(), user.getName(), user.getEmail(),
            user.getRole(), user.getStatus());
    }

    private AuthResponse.OrganizationSummaryDto toOrgSummary(OrganizationEntity org, MembershipRole role) {
        return new AuthResponse.OrganizationSummaryDto(
            org.getId(), org.getName(), org.getType(), org.getVerificationStatus(),
            org.getServiceArea(), org.getContact(), role);
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
