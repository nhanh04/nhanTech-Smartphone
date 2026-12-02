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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates requests via HTTP-only DB-backed session cookie and loads up-to-date user state.
 */
@Component
class SessionAuthenticationFilter extends OncePerRequestFilter {

    private final SessionService sessionService;
    private final UserAccessService userAccessService;

    SessionAuthenticationFilter(SessionService sessionService, UserAccessService userAccessService) {
        this.sessionService = sessionService;
        this.userAccessService = userAccessService;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            sessionService.extractSessionToken(request)
                .flatMap(sessionService::findActiveSession)
                .ifPresent(session -> {
                    UserAuthView user = userAccessService.findAuthById(session.getUserId()).orElse(null);
                    if (user != null && user.status() == UserStatus.ACTIVE) {
                        authenticateUser(user, request);
                    } else {
                        sessionService.revokeSessionById(session.getId());
                    }
                });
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
