package com.getmytix.catalog.config;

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
                // Browsing is public: forcing login before users can even see
                // listings kills conversion. Login is needed at booking time.
                .requestMatchers(HttpMethod.GET, "/api/events/**", "/api/shows/**", "/api/venues/**")
                    .permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/organizer/**").hasAnyRole("ORGANIZER", "ADMIN"));
    }
}
