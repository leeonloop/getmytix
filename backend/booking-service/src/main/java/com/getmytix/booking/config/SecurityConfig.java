package com.getmytix.booking.config;

import com.getmytix.common.BaseSecurityConfig;
import com.getmytix.common.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig extends BaseSecurityConfig {
    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        super(jwtFilter);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // No public booking endpoints: base config requires auth for everything
        // except health/swagger.
        return buildChain(http, auth -> { });
    }
}
