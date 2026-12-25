
package com.rahim.crm.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import com.rahim.crm.Security.CustomUserDetailsService;
import com.rahim.crm.Security.JwtAuthenticationFilter;
import com.rahim.crm.Security.FirstLoginPasswordChangeFilter;
import com.rahim.crm.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final FirstLoginPasswordChangeFilter firstLoginPasswordChangeFilter;
    private final CustomUserDetailsService userDetailsService;

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            FirstLoginPasswordChangeFilter firstLoginPasswordChangeFilter,
            CustomUserDetailsService userDetailsService) {

        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.firstLoginPasswordChangeFilter = firstLoginPasswordChangeFilter;
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {

        return configuration.getAuthenticationManager();
    }

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:3000}")
    private String allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(Arrays.asList(allowedOrigins.split(",")));
        config.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(
                List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint((request, response, authException) -> {

                            ErrorResponse body = new ErrorResponse(
                                    HttpStatus.UNAUTHORIZED.value(),
                                    "Unauthorized",
                                    "Authentication is required to access this resource.",
                                    request.getRequestURI());

                            writeJson(
                                    response,
                                    HttpServletResponse.SC_UNAUTHORIZED,
                                    body);
                        })

                        .accessDeniedHandler((request, response, accessDeniedException) -> {

                            ErrorResponse body = new ErrorResponse(
                                    HttpStatus.FORBIDDEN.value(),
                                    "Forbidden",
                                    "You do not have permission to access this resource.",
                                    request.getRequestURI());

                            writeJson(
                                    response,
                                    HttpServletResponse.SC_FORBIDDEN,
                                    body);
                        }))

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/forgot-password",
                                "/api/auth/verify-otp",
                                "/api/auth/reset-password")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/change-password")
                        .authenticated()

                        .requestMatchers("/api/branches/**")
                        .hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/test/roles/admin")
                        .hasRole("ADMIN")

                        // Technician operational endpoints
                        .requestMatchers(
                                "/api/technicians/duty/**",
                                "/api/technicians/location/**",
                                "/api/technicians/assignments/**",
                                "/api/technicians/complaints/**",
                                "/api/technicians/*/feedback")
                        .authenticated()

                        // ADMIN and BRANCH_MANAGER can manage technicians in their scope.
                        // TechnicianService enforces branch ownership.
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/technicians/**")
                        .hasAnyRole("ADMIN", "BRANCH_MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/technicians/branch/**",
                                "/api/technicians/**")
                        .hasAnyRole("ADMIN", "BRANCH_MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/technicians/**")
                        .hasAnyRole("ADMIN", "BRANCH_MANAGER")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/technicians/*/activate",
                                "/api/technicians/*/deactivate")
                        .hasAnyRole("ADMIN", "BRANCH_MANAGER")

                        // All other technician account management is ADMIN-only.
                        .requestMatchers("/api/technicians/**")
                        .hasRole("ADMIN")

                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/actuator/info")
                        .permitAll()

                        .requestMatchers(
                                "/api/products"
                        ).permitAll()
                        .anyRequest().authenticated())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authenticationProvider(authenticationProvider())

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class)

                .addFilterAfter(
                        firstLoginPasswordChangeFilter,
                        JwtAuthenticationFilter.class)

                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable());

        return http.build();
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(
            JwtAuthenticationFilter filter) {

        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }

    @Bean
    public FilterRegistrationBean<FirstLoginPasswordChangeFilter>
    firstLoginFilterRegistration(FirstLoginPasswordChangeFilter filter) {

        FilterRegistrationBean<FirstLoginPasswordChangeFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }

    private void writeJson(
            HttpServletResponse response,
            int status,
            Object body) throws java.io.IOException {

        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        MAPPER.writeValue(response.getOutputStream(), body);
    }
}
