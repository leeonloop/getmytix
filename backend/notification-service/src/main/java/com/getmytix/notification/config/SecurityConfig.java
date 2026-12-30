package com.getmytix.notification.config;

import com.getmytix.common.BaseSecurityConfig;
import com.getmytix.common.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig extends BaseSecurityConfig {
    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        super(jwtFilter);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return buildChain(http, auth -> auth
                // Creating notifications via REST is an admin/internal action.
                .requestMatchers(HttpMethod.POST, "/api/notifications").hasRole("ADMIN"));
    }
}
