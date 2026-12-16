package com.sep.core_service.security;

import java.security.Principal;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.core.GrantedAuthority;

import lombok.Getter;

@Getter
public class CustomUserPrincipal implements Principal {

    private final UUID id;
    private final String username;
    private final String fullName;
    private final Set<String> roles;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserPrincipal(
            UUID id,
            String username,
            String fullName,
            Set<String> roles,
            Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.roles = Collections.unmodifiableSet(roles);
        this.authorities = Collections.unmodifiableCollection(authorities);
    }

    @Override
    public String getName() {
        return this.username;
    }

    public boolean hasRole(String role) {
        return roles.contains(role.toUpperCase());
    }
}
