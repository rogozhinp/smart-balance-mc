package com.smartbalance.auth;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testng.annotations.Test;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class AuthControllerTest extends AbstractTestNGSpringContextTests {

  @Autowired private WebTestClient webTestClient;

  @Test
  public void getUserInfo_withValidJwt_returnsUserInfo() {
    webTestClient
        .mutateWith(
            mockJwt()
                .jwt(
                    jwt ->
                        jwt.subject("user-123")
                            .claim("preferred_username", "test-client")
                            .claim("email", "test@example.com")
                            .claim("realm_access", Map.of("roles", List.of("CLIENT", "ANALYST")))))
        .get()
        .uri("/auth/userinfo")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.sub")
        .isEqualTo("user-123")
        .jsonPath("$.preferredUsername")
        .isEqualTo("test-client")
        .jsonPath("$.email")
        .isEqualTo("test@example.com")
        .jsonPath("$.roles[0]")
        .isEqualTo("CLIENT")
        .jsonPath("$.roles[1]")
        .isEqualTo("ANALYST");
  }

  @Test
  public void getUserInfo_withAdminRole_returnsAdminRole() {
    webTestClient
        .mutateWith(
            mockJwt()
                .jwt(
                    jwt ->
                        jwt.subject("admin-456")
                            .claim("preferred_username", "test-admin")
                            .claim("email", "admin@example.com")
                            .claim("realm_access", Map.of("roles", List.of("ADMIN")))))
        .get()
        .uri("/auth/userinfo")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.sub")
        .isEqualTo("admin-456")
        .jsonPath("$.preferredUsername")
        .isEqualTo("test-admin")
        .jsonPath("$.roles[0]")
        .isEqualTo("ADMIN");
  }

  @Test
  public void getUserInfo_withNoRealmAccess_returnsEmptyRoles() {
    webTestClient
        .mutateWith(
            mockJwt()
                .jwt(jwt -> jwt.subject("user-789").claim("preferred_username", "no-roles-user")))
        .get()
        .uri("/auth/userinfo")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.sub")
        .isEqualTo("user-789")
        .jsonPath("$.roles")
        .isEmpty();
  }

  @Test
  public void getUserInfo_withoutJwt_returns401() {
    webTestClient.get().uri("/auth/userinfo").exchange().expectStatus().isUnauthorized();
  }
}
