package com.sep.core_service.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.sep.core_service.entity.Permission;
import com.sep.core_service.entity.Role;
import com.sep.core_service.entity.User;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.security.CustomUserPrincipal;
import com.sep.core_service.utils.JwtUtils;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Autowired private JwtUtils jwtUtils;
    @Autowired private UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7).trim();
                if (!token.isEmpty() && SecurityContextHolder.getContext().getAuthentication() == null) {
                    Optional<Claims> claimsOpt = jwtUtils.parseClaimsSafe(token);
                    if (claimsOpt.isPresent()) {
                        Claims claims = claimsOpt.get();
                        String username = claims.getSubject();
                        Integer tokenVer = jwtUtils.extractTokenVersion(claims);

                        if (username != null) {
                            userRepository.findByUsername(username).ifPresent(user -> {
                                boolean isActive = "ACTIVE".equalsIgnoreCase(user.getStatus());
                                int currentVer = user.getTokenVersion() != null ? user.getTokenVersion() : 0;
                                if (!isActive || !tokenVer.equals(currentVer)) {
                                    return;
                                }

                                List<GrantedAuthority> authorities = new ArrayList<>();
                                Set<String> roleNames = new HashSet<>();

                                if (user.getRoles() != null) {
                                    for (Role role : user.getRoles()) {
                                        if (role.getName() != null) {
                                            String rName = role.getName().toUpperCase();
                                            roleNames.add(rName);
                                            authorities.add(new SimpleGrantedAuthority("ROLE_" + rName));
                                        }
                                        if (role.getPermissions() != null) {
                                            for (Permission perm : role.getPermissions()) {
                                                if (perm.getName() != null) {
                                                    authorities.add(new SimpleGrantedAuthority(perm.getName()));
                                                }
                                            }
                                        }
                                    }
                                }

                                CustomUserPrincipal principal = new CustomUserPrincipal(
                                        user.getId(),
                                        user.getUsername(),
                                        user.getFullName(),
                                        roleNames,
                                        authorities
                                );

                                UsernamePasswordAuthenticationToken authToken =
                                        new UsernamePasswordAuthenticationToken(principal, null, authorities);
                                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                                SecurityContextHolder.getContext().setAuthentication(authToken);
                            });
                        }
                    }
                }
            }
        } catch (Exception ex) {
            log.debug("Ignoring invalid JWT token on {}: {}", request.getRequestURI(), ex.getMessage());
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
