package com.metho.tenantgate.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.convert.converter.Converter
import org.springframework.http.HttpMethod
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig(
    @Value("\${tenantgate.security.jwt.issuer-uri}") private val issuerUri: String,
    @Value("\${tenantgate.security.jwt.jwk-set-uri}") private val jwkSetUri: String,
    @Value("\${tenantgate.security.internal-service-client-ids:tenantgate-audit-listener,tenantgate-legacy-user-reader}") private val internalServiceClientIds: String,
    @Value("\${tenantgate.security.cors.allowed-origins:http://localhost:5173}") private val allowedOrigins: String
) {

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        jwtAuthenticationConverter: Converter<Jwt, AbstractAuthenticationToken>
    ): SecurityFilterChain {
        return http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .cors { }
            .authorizeHttpRequests {
                it.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                it.requestMatchers("/error").permitAll()
                it.anyRequest().authenticated()
            }
            .oauth2ResourceServer { resourceServer ->
                resourceServer.jwt { jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter) }
            }
            .build()
    }

    @Bean
    @ConditionalOnMissingBean(JwtDecoder::class)
    fun jwtDecoder(): JwtDecoder {
        val decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build()
        val validator: OAuth2TokenValidator<Jwt> = DelegatingOAuth2TokenValidator(
            JwtValidators.createDefaultWithIssuer(issuerUri),
            OAuth2TokenValidator { jwt ->
                val tenantId = jwt.getClaimAsString("tenant_id")
                val clientId = jwt.getClaimAsString("azp") ?: jwt.getClaimAsString("client_id")
                if (!tenantId.isNullOrBlank() || isInternalServiceClient(clientId)) {
                    org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success()
                } else {
                    org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.failure(
                        org.springframework.security.oauth2.core.OAuth2Error(
                            "invalid_token",
                            "tenant_id is required unless the token is issued to the internal audit listener client",
                            null
                        )
                    )
                }
            }
        )
        decoder.setJwtValidator(validator)
        return decoder
    }

    @Bean
    fun jwtAuthenticationConverter(): Converter<Jwt, AbstractAuthenticationToken> {
        return Converter { jwt ->
            val authorities = mutableSetOf<GrantedAuthority>()
            authorities += extractRealmRoles(jwt).map { SimpleGrantedAuthority("ROLE_$it") }
            authorities += extractPermissions(jwt).map { SimpleGrantedAuthority("PERM_$it") }
            authorities += extractClientIds(jwt).map { SimpleGrantedAuthority("CLIENT_$it") }
            JwtAuthenticationToken(jwt, authorities, principalName(jwt))
        }
    }

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val configuration = CorsConfiguration().apply {
            allowedOrigins = this@SecurityConfig.allowedOrigins
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            allowedHeaders = listOf("*")
            exposedHeaders = listOf("Authorization")
            allowCredentials = true
        }

        return UrlBasedCorsConfigurationSource().apply {
            registerCorsConfiguration("/**", configuration)
        }
    }

    private fun principalName(jwt: Jwt): String {
        return jwt.getClaimAsString("preferred_username")
            ?: jwt.getClaimAsString("azp")
            ?: jwt.subject
    }

    private fun extractRealmRoles(jwt: Jwt): Set<String> {
        val realmAccess = jwt.claims["realm_access"] as? Map<*, *> ?: return emptySet()
        val roles = realmAccess["roles"] as? Collection<*> ?: return emptySet()
        return roles.mapNotNull { it as? String }.filter { it.isNotBlank() }.toSet()
    }

    private fun extractPermissions(jwt: Jwt): Set<String> {
        val permissions = jwt.claims["permissions"] ?: return emptySet()
        return when (permissions) {
            is String -> permissions.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()

            is Collection<*> -> permissions.mapNotNull { it as? String }
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()

            else -> emptySet()
        }
    }

    private fun extractClientIds(jwt: Jwt): Set<String> {
        val clientIds = mutableSetOf<String>()
        jwt.getClaimAsString("azp")?.takeIf { it.isNotBlank() }?.let(clientIds::add)
        jwt.getClaimAsString("client_id")?.takeIf { it.isNotBlank() }?.let(clientIds::add)
        return clientIds
    }

    private fun isInternalServiceClient(clientId: String?): Boolean {
        if (clientId.isNullOrBlank()) {
            return false
        }
        return internalServiceClientIds
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .contains(clientId)
    }
}
