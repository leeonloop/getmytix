package com.getmytix.common;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Shared security baseline. Each service extends this and only declares which
 * paths are public / role-restricted for ITS api; everything else (stateless
 * sessions, CSRF off, JWT filter, 401 JSON) is identical everywhere.
 *
 * WHY stateless + CSRF disabled: we authenticate with a Bearer token in a header,
 * not a cookie, so there is no session to hijack and CSRF does not apply. This is
 * the standard setup for token-based REST APIs (it would be wrong for cookie auth).
 */
public abstract class BaseSecurityConfig {

    protected final JwtAuthenticationFilter jwtFilter;

    protected BaseSecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    /** Paths every service exposes without auth: health checks + API docs. */
    private static final String[] ALWAYS_PUBLIC = {
            "/actuator/health", "/actuator/info",
            "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**"
    };

    /**
     * @param http           the builder from the service's @Bean method
     * @param customizer     service-specific rules, applied BEFORE the defaults so
     *                       they win (Spring Security uses first match)
     */
    protected SecurityFilterChain buildChain(HttpSecurity http,
                                             org.springframework.security.config.Customizer<
                                                     org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry> customizer)
            throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable) // CORS is handled once, at the gateway
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(ALWAYS_PUBLIC).permitAll()
                            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                    customizer.customize(auth);
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(e -> e
                        // 401 (not Spring's default 403) when no/invalid token: the client
                        // should send the user to login, not tell them "forbidden".
                        .authenticationEntryPoint((req, res, ex) -> {
                            res.setStatus(401);
                            res.setContentType("application/json");
                            res.getWriter().write(
                                    "{\"status\":401,\"error\":\"Unauthorized\","
                                            + "\"message\":\"Login required or token expired\"}");
                        }))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
