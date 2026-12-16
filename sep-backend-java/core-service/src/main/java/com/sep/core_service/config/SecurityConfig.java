package com.sep.core_service.config;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sep.core_service.exception.ApiErrorResponse;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Autowired private JwtAuthenticationFilter jwtFilter;
    @Autowired private ObjectMapper objectMapper;

    @Value("${app.cors.allowed-origins:http://localhost:5173}")
    private String allowedOriginsRaw;

    @Value("${app.swagger.enabled:true}")
    private boolean swaggerEnabled;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding("UTF-8");
                    ApiErrorResponse body = ApiErrorResponse.builder()
                            .status(HttpStatus.UNAUTHORIZED.value())
                            .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                            .message("Phiên đăng nhập không hợp lệ hoặc đã hết hạn. Vui lòng đăng nhập lại!")
                            .path(request.getRequestURI())
                            .timestamp(LocalDateTime.now())
                            .build();
                    objectMapper.writeValue(response.getWriter(), body);
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpStatus.FORBIDDEN.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setCharacterEncoding("UTF-8");
                    ApiErrorResponse body = ApiErrorResponse.builder()
                            .status(HttpStatus.FORBIDDEN.value())
                            .error(HttpStatus.FORBIDDEN.getReasonPhrase())
                            .message("Bạn không có quyền truy cập chức năng này!")
                            .path(request.getRequestURI())
                            .timestamp(LocalDateTime.now())
                            .build();
                    objectMapper.writeValue(response.getWriter(), body);
                })
            )
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                auth.requestMatchers(
                        "/api/auth/login",
                        "/api/users/register",
                        "/actuator/health",
                        "/error"
                ).permitAll();

                if (swaggerEnabled) {
                    auth.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                }

                // Authenticated common endpoints
                auth.requestMatchers("/api/auth/me", "/api/auth/logout", "/api/auth/change-password").authenticated();
                auth.requestMatchers(HttpMethod.GET, "/api/semesters/active").authenticated();
                auth.requestMatchers(HttpMethod.GET, "/api/subjects", "/api/subjects/**").authenticated();
                auth.requestMatchers(HttpMethod.GET, "/api/classrooms", "/api/classrooms/**").authenticated();

                // Admin-only routes
                auth.requestMatchers("/api/admin/**").hasRole("ADMIN");
                auth.requestMatchers("/api/users/**").hasRole("ADMIN");
                auth.requestMatchers(HttpMethod.POST, "/api/subjects/**").hasRole("ADMIN");
                auth.requestMatchers(HttpMethod.PUT, "/api/subjects/**").hasRole("ADMIN");
                auth.requestMatchers(HttpMethod.DELETE, "/api/subjects/**").hasRole("ADMIN");
                auth.requestMatchers(HttpMethod.POST, "/api/classrooms/**").hasRole("ADMIN");
                auth.requestMatchers(HttpMethod.PUT, "/api/classrooms/**").hasRole("ADMIN");
                auth.requestMatchers(HttpMethod.DELETE, "/api/classrooms/**").hasRole("ADMIN");

                // Lecturer & Admin routes
                auth.requestMatchers("/api/lecturer/**").hasAnyRole("LECTURER", "ADMIN");
                auth.requestMatchers(HttpMethod.POST, "/api/grades/save-final").hasAnyRole("LECTURER", "ADMIN");
                auth.requestMatchers(HttpMethod.POST, "/api/attendance/sessions/**").hasAnyRole("LECTURER", "ADMIN");

                // Student routes
                auth.requestMatchers("/api/students/**").hasRole("STUDENT");
                auth.requestMatchers("/api/student-portal/**").hasAnyRole("STUDENT", "ADMIN");

                auth.anyRequest().authenticated();
            })
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOriginsRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With"));
        configuration.setExposedHeaders(List.of("Content-Disposition"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
