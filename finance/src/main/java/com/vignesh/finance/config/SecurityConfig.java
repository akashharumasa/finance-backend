package com.vignesh.finance.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vignesh.finance.security.UserDetailsServiceImpl;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    // Returns 401 JSON for requests with no/invalid JWT token, or for disabled accounts.
    @Bean
    public AuthenticationEntryPoint unauthorizedEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");

            Throwable cause = authException.getCause() != null ? authException.getCause() : authException;
            String message = (cause instanceof DisabledException || authException instanceof DisabledException)
                    ? "Account is inactive. Please contact your administrator."
                    : "Unauthorized: Authentication token is missing or invalid";

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("timestamp", LocalDateTime.now().toString());
            body.put("status", HttpServletResponse.SC_UNAUTHORIZED);
            body.put("error", "Unauthorized");
            body.put("message", message);
            body.put("path", request.getRequestURI());

            new ObjectMapper().writeValue(response.getOutputStream(), body);
        };
    }

    // FIX: Explicit AccessDeniedHandler returning JSON 403.
    //
    // Without this, Spring Security's ExceptionTranslationFilter handles
    // AccessDeniedException by checking authenticationTrustResolver.isFullyAuthenticated().
    // In some Spring Security 6 configurations (stateless JWT, no session), authenticated
    // users are not always recognised as "fully authenticated" by the trust resolver,
    // causing ExceptionTranslationFilter to invoke the AuthenticationEntryPoint (401)
    // instead of the AccessDeniedHandler (403).
    //
    // Registering an explicit AccessDeniedHandler short-circuits that check entirely:
    // when Spring Security catches AccessDeniedException it now goes straight here and
    // writes a 403 JSON response, which is what tests 7.3-7.5 and 7.9-7.11 expect.
    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("timestamp", LocalDateTime.now().toString());
            body.put("status", HttpServletResponse.SC_FORBIDDEN);
            body.put("error", "Forbidden");
            body.put("message", "You don't have permission to access this resource");
            body.put("path", request.getRequestURI());

            new ObjectMapper().writeValue(response.getOutputStream(), body);
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(unauthorizedEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler())
                )
                .authorizeHttpRequests(auth ->
                        auth
                                .requestMatchers("/api/auth/login").permitAll()
                                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()

                                // ALL ROLES: Dashboard (read-only analytics)
                                .requestMatchers("/api/dashboard/**").hasAnyRole("VIEWER", "ANALYST", "ADMIN")

                                // ADMIN-only finance write operations (declared before the broad wildcard)
                                .requestMatchers(
                                        "/api/finance/create",
                                        "/api/finance/update/**",
                                        "/api/finance/delete/**",
                                        "/api/finance/restore/**",
                                        "/api/finance/deleted"
                                ).hasRole("ADMIN")

                                // ANALYST & ADMIN: read access to records and search
                                .requestMatchers("/api/finance/**").hasAnyRole("ANALYST", "ADMIN")

                                // ADMIN: user management
                                .requestMatchers("/api/admin/**", "/api/users/**").hasRole("ADMIN")

                                .anyRequest().authenticated()
                );

        http.authenticationProvider(authenticationProvider());
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
