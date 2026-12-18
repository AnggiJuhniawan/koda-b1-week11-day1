package com.koda.kodastore.auth.config;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.DispatcherType;

@EnableMethodSecurity
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {
        @Bean
        JwtAuthenticationConverter roleCoverter() {
                var roles = new JwtGrantedAuthoritiesConverter();
                roles.setAuthoritiesClaimName("roles");
                roles.setAuthorityPrefix("ROLE_");
                var converter = new JwtAuthenticationConverter();
                converter.setJwtGrantedAuthoritiesConverter(roles);
                return converter;
        }

        @Bean
        SecurityFilterChain apiSecurity(HttpSecurity http, JwtAuthenticationConverter converter) throws Exception {
                return http
                                .cors(withDefaults())
                                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/v1/**"))
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(rules -> rules
                                                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                                                .requestMatchers(HttpMethod.POST,
                                                                "/api/v1/auth/register",
                                                                "/api/v1/auth/login")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.GET,
                                                                "/api/v1/products", "/api/v1/products/search",
                                                                "/api/v1/products/{id:[0-9]+}",
                                                                "/api/v1/products/by-category/{id:[0-9]+}",
                                                                "/api/v1/products/catalog")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()
                                                .requestMatchers(HttpMethod.GET, "/api/v1/demo/notifications/{eventId}")
                                                .hasRole("CUSTOMER")
                                                .requestMatchers(HttpMethod.POST, "/api/v1/demo/notifications")
                                                .hasRole("CUSTOMER")
                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/v1/reservations",
                                                                "/api/v1/demo/reservations/rollback")
                                                .hasRole("CUSTOMER")
                                                .requestMatchers(HttpMethod.GET, "/api/v1/reservations/{id: [0-9]+}")
                                                .hasRole("CUSTOMER")
                                                .anyRequest().denyAll())
                                .exceptionHandling(errors -> errors
                                                .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint()))
                                .oauth2ResourceServer(resource -> resource
                                                .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                                .build();
        }
}
