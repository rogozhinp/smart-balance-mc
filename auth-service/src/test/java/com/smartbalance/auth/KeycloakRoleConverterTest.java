package com.smartbalance.auth;

import com.smartbalance.auth.security.KeycloakRoleConverter;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.testng.Assert;
import org.testng.annotations.Test;

public class KeycloakRoleConverterTest {

  private final KeycloakRoleConverter converter = new KeycloakRoleConverter();

  @Test
  public void convert_withRoles_returnsAuthorities() {
    Jwt jwt = buildJwt(Map.of("realm_access", Map.of("roles", List.of("CLIENT", "ADMIN"))));

    Collection<GrantedAuthority> authorities = converter.convert(jwt);

    Assert.assertEquals(authorities.size(), 2);
    Assert.assertTrue(authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT")));
    Assert.assertTrue(authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
  }

  @Test
  public void convert_withNoRealmAccess_returnsEmpty() {
    Jwt jwt = buildJwt(Map.of());

    Collection<GrantedAuthority> authorities = converter.convert(jwt);

    Assert.assertTrue(authorities.isEmpty());
  }

  @Test
  public void convert_withEmptyRoles_returnsEmpty() {
    Jwt jwt = buildJwt(Map.of("realm_access", Map.of("roles", List.of())));

    Collection<GrantedAuthority> authorities = converter.convert(jwt);

    Assert.assertTrue(authorities.isEmpty());
  }

  private Jwt buildJwt(Map<String, Object> claims) {
    Jwt.Builder builder =
        Jwt.withTokenValue("mock-token")
            .header("alg", "RS256")
            .subject("test-user")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(3600));
    claims.forEach(builder::claim);
    return builder.build();
  }
}
