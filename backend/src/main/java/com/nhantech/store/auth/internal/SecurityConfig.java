package com.nhantech.store.auth.internal;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhantech.store.common.api.CorrelationIdFilter;
import com.nhantech.store.common.api.ErrorResponse;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.common.security.AccessDeniedAuditEvent;
import com.nhantech.store.common.security.AuthPrincipal;
import com.nhantech.store.common.security.SecurityUtils;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
class SecurityConfig {

    private final SessionAuthenticationFilter sessionAuthenticationFilter;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final List<String> allowedOrigins;

    SecurityConfig(
        SessionAuthenticationFilter sessionAuthenticationFilter,
        ObjectMapper objectMapper,
        ApplicationEventPublisher eventPublisher,
        @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:3000}") String originsCsv
    ) {
        this.sessionAuthenticationFilter = sessionAuthenticationFilter;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
        this.allowedOrigins = Arrays.stream(originsCsv.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .headers(headers -> headers
                .frameOptions(frame -> frame.deny())
                .contentTypeOptions(Customizer.withDefaults())
                .referrerPolicy(ref -> ref.policy(
                    ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .permissionsPolicyHeader(perm -> perm.policy("geolocation=(self), camera=(), microphone=()"))
            )
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/api/v1/auth/register",
                    "/api/v1/auth/verify-email",
                    "/api/v1/auth/resend-verification-otp",
                    "/api/v1/auth/login",
                    "/api/v1/auth/logout",
                    "/api/v1/auth/forgot-password",
                    "/api/v1/auth/reset-password",
                    "/api/v1/payments/vnpay/ipn",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/uploads/**",
                    "/demo-products/**",
                    "/actuator/health"
                ).permitAll()
                .requestMatchers(HttpMethod.GET,
                    "/api/v1/products",
                    "/api/v1/products/**",
                    "/api/v1/categories",
                    "/api/v1/brands"
                ).permitAll()
                .requestMatchers("/api/v1/admin/**").hasAnyRole("ADMIN", "STAFF")
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) ->
                    writeError(response, ErrorCode.UNAUTHORIZED, request.getRequestURI()))
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    AuthPrincipal principal = SecurityUtils.currentPrincipal().orElse(null);
                    eventPublisher.publishEvent(new AccessDeniedAuditEvent(
                        principal != null ? principal.userId() : null,
                        principal != null ? principal.email() : "ANONYMOUS",
                        request.getRequestURI(),
                        request.getMethod(),
                        request.getRemoteAddr()
                    ));
                    writeError(response, ErrorCode.FORBIDDEN, request.getRequestURI());
                })
            )
            .addFilterBefore(sessionAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of(CorrelationIdFilter.HEADER_NAME));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private void writeError(HttpServletResponse response, ErrorCode code, String path) throws IOException {
        response.setStatus(code.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ErrorResponse body = ErrorResponse.of(
            code.name(),
            code.getDefaultMessage(),
            Map.of(),
            path,
            MDC.get(CorrelationIdFilter.MDC_KEY)
        );
        objectMapper.writeValue(response.getWriter(), body);
    }
}
