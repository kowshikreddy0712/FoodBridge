package com.foodbridge.common.config;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.foodbridge.auth.UserRole;

public record UserPrincipal(
    Long userId,
    String email,
    UserRole role,
    Long organizationId
) {
    public Collection<? extends GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
