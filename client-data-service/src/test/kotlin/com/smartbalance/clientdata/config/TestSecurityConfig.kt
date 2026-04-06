package com.smartbalance.clientdata.config

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import java.time.Instant

@TestConfiguration
class TestSecurityConfig {

    @Bean
    fun jwtDecoder(): JwtDecoder = JwtDecoder { token ->
        val roles = when {
            token.contains("ADMIN") -> listOf("ADMIN")
            token.contains("ANALYST") -> listOf("ANALYST")
            else -> listOf("CLIENT")
        }
        Jwt.withTokenValue(token)
            .header("alg", "RS256")
            .subject("test-user")
            .claim("preferred_username", "test-user")
            .claim("realm_access", mapOf("roles" to roles))
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(3600))
            .build()
    }
}
