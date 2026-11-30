package com.payment.backoffice.security;

import com.payment.common.config.EnableRefreshableProperties;
import com.payment.common.config.Refreshable;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Stateless resource server for Keycloak tokens (realm backoffice). The token proves who the caller is; what they
 * may do comes from the access module ({@code BackofficeAuthenticationConverter}): the user's authorities, not the
 * token's roles. Open without a token: only the paths below (login, refresh, logout, health probes; their methods
 * carry {@code @PublicEndpoint}). Every other request goes through the access module's endpoint rule
 * ({@code EndpointAuthorization}): an enabled user, and the authorities the endpoint names in
 * {@code security.api_authorities} (none = every user). 401 and 403 are Problem Details.
 */
@Configuration(proxyBeanMethods = false)

@EnableRefreshableProperties(CorsSettings.class)
class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            Converter<Jwt, AbstractAuthenticationToken> backofficeAuthentication,
                                            AuthorizationManager<RequestAuthorizationContext> endpointAuthorization,
                                            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver)
            throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/login", "/api/auth/refresh", "/api/auth/logout").permitAll()
                        .anyRequest().access(endpointAuthorization))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(backofficeAuthentication))
                        .authenticationEntryPoint(authenticationEntryPoint(resolver))
                        .accessDeniedHandler(accessDeniedHandler(resolver)))
                .addFilterAfter(new CurrentUserFilter(), BearerTokenAuthenticationFilter.class)
                .build();
    }

    /** CORS for the backoffice UI; the origins apply at once on a config refresh ({@link CorsSettings}). */
    @Bean
    CorsConfigurationSource corsConfigurationSource(Refreshable<CorsSettings> cors) {
        AtomicReference<CorsConfigurationSource> current = new AtomicReference<>(apiCors(cors.get()));
        cors.onChange(settings -> current.set(apiCors(settings)));
        return request -> current.get().getCorsConfiguration(request);
    }

    private static CorsConfigurationSource apiCors(CorsSettings settings) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(settings.allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT, HttpHeaders.ACCEPT_LANGUAGE));
        config.setExposedHeaders(List.of(HttpHeaders.WWW_AUTHENTICATE, HttpHeaders.LOCATION));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    private static AuthenticationEntryPoint authenticationEntryPoint(HandlerExceptionResolver resolver) {
        BearerTokenAuthenticationEntryPoint bearer = new BearerTokenAuthenticationEntryPoint();
        return (request, response, ex) -> {
            bearer.commence(request, response, ex);
            resolve(resolver, request, response, ex);
        };
    }

    private static AccessDeniedHandler accessDeniedHandler(HandlerExceptionResolver resolver) {
        BearerTokenAccessDeniedHandler bearer = new BearerTokenAccessDeniedHandler();
        return (request, response, ex) -> {
            bearer.handle(request, response, ex);
            resolve(resolver, request, response, ex);
        };
    }

    private static void resolve(HandlerExceptionResolver resolver, HttpServletRequest request,
                                HttpServletResponse response, Exception ex) {
        resolver.resolveException(request, response, null, ex);
    }
}
