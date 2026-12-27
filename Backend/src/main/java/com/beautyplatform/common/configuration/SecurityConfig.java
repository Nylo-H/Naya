package com.beautyplatform.common.configuration;

import com.beautyplatform.auth.infrastructure.JwtAuthenticationEntryPoint;
import com.beautyplatform.auth.infrastructure.JwtAuthenticationFilter;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${app.cors.allowed-origins:http://localhost:3000,http://localhost:5173}")
    private String allowedOrigins;

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(jwtAuthenticationEntryPoint))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/v1/auth/**", "/v1/auth/forgot-password", "/v1/auth/reset-password", "/v1/auth/send-verification", "/v1/auth/verify-email").permitAll()
                        .requestMatchers("/v1/health/**").permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/professionals", "/v1/professionals/*").permitAll()
                        // /v1/salons/me must be authenticated BEFORE the wildcard
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/salons/me").authenticated()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/salons", "/v1/salons/*/members").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/salons/{id:[0-9]+}").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/services", "/v1/services/*").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/portfolios/*", "/v1/professionals/*/portfolio").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/availability/**").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/professionals/*/reviews", "/v1/professionals/*/reviews/average").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/v1/professionals/*/reliability").permitAll()
                        // /reliability/history exposes per-event details (NO_SHOW, CANCELLED_LATE) — requires auth
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.asList(allowedOrigins.split(",")));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
