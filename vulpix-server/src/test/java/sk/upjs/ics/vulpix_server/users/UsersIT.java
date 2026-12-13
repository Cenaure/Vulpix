package sk.upjs.ics.vulpix_server.users;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import sk.upjs.ics.dto.auth.RefreshDto;
import sk.upjs.ics.dto.auth.SignInDto;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.ITTestConfiguration;
import sk.upjs.ics.vulpix_server.modules.users.UserJsonDataLoader;
import sk.upjs.ics.vulpix_server.modules.users.UserRepository;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("e2e")
@Import(ITTestConfiguration.class)
public class UsersIT {
  @Autowired private RestTestClient client;

  @Autowired private JdbcClient jdbc;
  @Autowired private UserJsonDataLoader seedLoader;
  @Autowired private UserRepository userRepository;

  @BeforeEach
  void resetDatabase() {
    // CASCADE also clears sessions
    jdbc.sql("TRUNCATE TABLE users CASCADE").update();
    seedLoader.run();
  }

  @Test
  void searchByUsername() {
    String token = this.signIn("e2e-test1@test.test", "e2e-01-1234").accessToken();

    // Search is case-insensitive
    UserDto user =
        this.client
            .get()
            .uri("/api/users/search?username={username}", "E2E-02")
            .headers(headers -> headers.setBearerAuth(token))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(UserDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(user).isNotNull();
    assertThat(user.username()).isEqualTo("e2e-02");
  }

  @Test
  void searchUnknownUsername() {
    String token = this.signIn("e2e-test1@test.test", "e2e-01-1234").accessToken();

    this.client
        .get()
        .uri("/api/users/search?username={username}", "nobody")
        .headers(headers -> headers.setBearerAuth(token))
        .exchange()
        .expectStatus()
        .isNoContent();
  }

  @Test
  void deactivateHidesUser() {
    TokenPair tokens = this.signIn("e2e-test2@test.test", "e2e-02-1234");
    String otherToken = this.signIn("e2e-test1@test.test", "e2e-01-1234").accessToken();

    this.client
        .post()
        .uri("/api/users/deactivate")
        .headers(headers -> headers.setBearerAuth(tokens.accessToken()))
        .exchange()
        .expectStatus()
        .isNoContent();

    // Sessions are revoked and the user can't sign in again
    this.client
        .post()
        .uri("/api/auth/refresh")
        .contentType(MediaType.APPLICATION_JSON)
        .body(new RefreshDto(tokens.refreshToken()))
        .exchange()
        .expectStatus()
        .isUnauthorized();
    this.client
        .post()
        .uri("/api/auth/sign-in")
        .contentType(MediaType.APPLICATION_JSON)
        .body(new SignInDto("e2e-test2@test.test", "e2e-02-1234", "e2e"))
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.WRONG_CREDENTIALS.name());

    this.client
        .get()
        .uri("/api/users/search?username={username}", "e2e-02")
        .headers(headers -> headers.setBearerAuth(otherToken))
        .exchange()
        .expectStatus()
        .isNoContent();
  }

  @Test
  void deactivateWithoutAuthHeader() {
    this.client.post().uri("/api/users/deactivate").exchange().expectStatus().isUnauthorized();
  }

  @Test
  void updateAvatarStoresImageId() {
    User user = this.userRepository.findByEmail("e2e-test1@test.test").orElseThrow();
    UUID avatarId = UUID.randomUUID();

    User updated = this.userRepository.updateAvatar(user.id(), avatarId).orElseThrow();

    assertThat(updated.avatarImg()).isEqualTo(avatarId);
    assertThat(this.userRepository.findById(user.id()).orElseThrow().avatarImg())
        .isEqualTo(avatarId);
  }

  @Test
  void updateAvatarOfDeactivatedUser() {
    User user = this.userRepository.findByEmail("e2e-test1@test.test").orElseThrow();
    this.userRepository.deactivate(user.id());

    assertThat(this.userRepository.updateAvatar(user.id(), UUID.randomUUID())).isEmpty();
  }

  private TokenPair signIn(String email, String password) {
    TokenPair tokens =
        this.client
            .post()
            .uri("/api/auth/sign-in")
            .contentType(MediaType.APPLICATION_JSON)
            .body(new SignInDto(email, password, "e2e"))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(TokenPair.class)
            .returnResult()
            .getResponseBody();

    assertThat(tokens).isNotNull();
    return tokens;
  }
}
