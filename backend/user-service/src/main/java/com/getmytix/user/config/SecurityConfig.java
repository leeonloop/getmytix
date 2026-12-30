package com.getmytix.user.config;

import com.getmytix.common.BaseSecurityConfig;
import com.getmytix.common.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig extends BaseSecurityConfig {

    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        super(jwtFilter);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return buildChain(http, auth -> auth
                // Only auth endpoints are public; /api/users/me needs a token.
                .requestMatchers("/api/auth/**").permitAll());
    }

    /**
     * BCrypt: deliberately slow + salted, so brute-forcing a leaked hash is
     * expensive. Never use MD5/SHA for passwords - they are fast by design,
     * which is exactly what an attacker wants.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
