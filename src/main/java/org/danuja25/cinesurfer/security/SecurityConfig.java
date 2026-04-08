package org.danuja25.cinesurfer.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.beans.factory.annotation.Value;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

        @Value("${app.cors.allowed-origins}")
        private List<String> allowedOrigins;

        @Value("${app.cors.allowed-methods}")
        private List<String> allowedMethods;

        @Value("${app.cors.allowed-headers}")
        private List<String> allowedHeaders;

        @Value("${app.cors.max-age}")
        private Long maxAge;

        @Bean
        public SecurityFilterChain filterChain(HttpSecurity httpSecurity, JwtDecoder jwtDecoder) throws Exception {
                httpSecurity
                                .cors(Customizer.withDefaults())
                                .csrf(csrf -> csrf.disable())
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers("/api/auth/**").permitAll()
                                                .requestMatchers("/api/auth/webauthn/authenticate/**").permitAll()
                                                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                                                .requestMatchers("/h2-console/**").permitAll()
                                                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                                                .requestMatchers("/v1/admin/**").hasRole("ADMIN")
                                                .requestMatchers("/actuator/**").hasRole("ADMIN")
                                                .anyRequest().authenticated())
                                .oauth2ResourceServer(oauth2 -> oauth2
                                                .jwt(jwt -> jwt
                                                                .decoder(jwtDecoder)
                                                                .jwtAuthenticationConverter(
                                                                                jwtAuthenticationConverter())))
                                .headers(headers -> headers
                                                .frameOptions(HeadersConfigurer.FrameOptionsConfig::disable)
                                                .contentSecurityPolicy(csp -> csp
                                                                .policyDirectives("default-src 'self'; script-src 'self'; object-src 'none'"))
                                                .referrerPolicy(referrer -> referrer
                                                                .policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                                                .contentTypeOptions(Customizer.withDefaults()));

                return httpSecurity.build();
        }

        /**
         * Custom JwtDecoder that accepts tokens issued by both localhost and
         * host.minikube.internal variants of the Keycloak issuer URI.
         * This is needed because tokens obtained from the host (via localhost)
         * have a different issuer than what the app sees from inside Minikube.
         *
         * Uses withJwkSetUri() directly to bypass the internal issuer validation
         * that fromIssuerLocation() performs.
         */
        @Bean
        public JwtDecoder jwtDecoder(
                        @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri) {
                // Build JWK set URI directly from the issuer URI (Keycloak convention)
                String jwkSetUri = issuerUri + "/protocol/openid-connect/certs";
                NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();

                // Build set of accepted issuers (both localhost and host.minikube.internal
                // variants)
                Set<String> acceptedIssuers = new HashSet<>();
                acceptedIssuers.add(issuerUri);
                if (issuerUri.contains("host.minikube.internal")) {
                        acceptedIssuers.add(issuerUri.replace("host.minikube.internal", "localhost"));
                } else if (issuerUri.contains("localhost")) {
                        acceptedIssuers.add(issuerUri.replace("localhost", "host.minikube.internal"));
                }

                OAuth2TokenValidator<Jwt> issuerValidator = token -> {
                        String tokenIssuer = token.getIssuer().toString();
                        if (acceptedIssuers.contains(tokenIssuer)) {
                                return OAuth2TokenValidatorResult.success();
                        }
                        return OAuth2TokenValidatorResult.failure(
                                        new OAuth2Error("invalid_issuer",
                                                        "The iss claim is not valid. Expected one of: "
                                                                        + acceptedIssuers,
                                                        null));
                };

                OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                                new JwtTimestampValidator(), issuerValidator);
                jwtDecoder.setJwtValidator(validator);

                return jwtDecoder;
        }

        @Bean
        public JwtAuthenticationConverter jwtAuthenticationConverter() {
                JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
                converter.setJwtGrantedAuthoritiesConverter(jwt -> {
                        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
                        if (realmAccess == null || !realmAccess.containsKey("roles")) {
                                return List.of();
                        }

                        Collection<String> roles = (Collection<String>) realmAccess.get("roles");
                        return roles.stream()
                                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                                        .collect(Collectors.toList());
                });
                return converter;
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration configuration = new CorsConfiguration();
                configuration.setAllowedOrigins(allowedOrigins);
                configuration.setAllowedMethods(allowedMethods);
                configuration.setAllowedHeaders(allowedHeaders);
                configuration.setAllowCredentials(true);
                configuration.setMaxAge(maxAge);
                configuration.setExposedHeaders(Arrays.asList(
                                "Authorization",
                                "Content-Type",
                                "X-Total-Count"));

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", configuration);
                return source;
        }
}