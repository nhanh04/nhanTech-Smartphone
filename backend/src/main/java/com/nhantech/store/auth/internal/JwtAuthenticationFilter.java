package com.nhantech.store.auth.internal;

import com.nhantech.store.common.security.AuthPrincipal;
import com.nhantech.store.user.UserAccessService;
import com.nhantech.store.user.UserAuthView;
import com.nhantech.store.user.UserStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates Bearer JWT tokens and loads up-to-date user roles/permissions/status.
 */
@Component
class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserAccessService userAccessService;

    JwtAuthenticationFilter(JwtService jwtService, UserAccessService userAccessService) {
        this.jwtService = jwtService;
        this.userAccessService = userAccessService;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)
            && SecurityContextHolder.getContext().getAuthentication() == null) {

            String token = header.substring(BEARER_PREFIX.length()).trim();
            jwtService.extractUserId(token)
                .flatMap(userAccessService::findAuthById)
                .filter(user -> user.status() == UserStatus.ACTIVE)
                .ifPresent(user -> authenticateUser(user, request));
        }

        filterChain.doFilter(request, response);
    }

    private void authenticateUser(UserAuthView user, HttpServletRequest request) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        user.roles().forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
        user.permissions().forEach(perm -> authorities.add(new SimpleGrantedAuthority(perm)));

        AuthPrincipal principal = new AuthPrincipal(
            user.id(),
            user.email(),
            user.fullName(),
            user.roles(),
            user.permissions()
        );

        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(principal, null, authorities);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
