package com.cazka.analytics.config;

import com.cazka.analytics.common.response.ApiErrorResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, RsaJwtVerifier jwtVerifier, ObjectMapper objectMapper, Clock clock) {
        JwtAuthenticationFilter jwtFilter =
                new JwtAuthenticationFilter(jwtVerifier, objectMapper, clock);

        return http.csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth ->
                        auth.requestMatchers("/actuator/health", "/actuator/health/**")
                                .permitAll()
                                .requestMatchers("/internal/v1/**")
                                .permitAll()
                                .requestMatchers(HttpMethod.GET, "/api/v1/analytics/**")
                                .hasAnyRole("OWNER", "OPERATOR")
                                .anyRequest()
                                .authenticated())
                .exceptionHandling(ex ->
                        ex.accessDeniedHandler(
                                        (_, response, _) -> {
                                            response.setStatus(HttpStatus.FORBIDDEN.value());
                                            response.setContentType(
                                                    MediaType.APPLICATION_JSON_VALUE);
                                            response.setCharacterEncoding(
                                                    StandardCharsets.UTF_8.name());
                                            ApiErrorResponse err =
                                                    ApiErrorResponse.of(
                                                            "ERR_FORBIDDEN_ROLE",
                                                            "Role tidak memiliki akses ke resource ini",
                                                            null,
                                                            clock.instant());
                                            response.getWriter()
                                                    .write(objectMapper.writeValueAsString(err));
                                        })
                                .authenticationEntryPoint((_, response, _) -> {
                                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                                    ApiErrorResponse err =
                                            ApiErrorResponse.of(
                                                    "ERR_UNAUTHORIZED",
                                                    "Autentikasi diperlukan",
                                                    null,
                                                    clock.instant());
                                    response.getWriter()
                                            .write(objectMapper.writeValueAsString(err));
                                }))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
