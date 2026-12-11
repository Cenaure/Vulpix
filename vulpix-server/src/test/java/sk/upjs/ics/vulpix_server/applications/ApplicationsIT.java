package sk.upjs.ics.vulpix_server.applications;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;
import sk.upjs.ics.dto.auth.SignInDto;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.ITTestConfiguration;
import sk.upjs.ics.vulpix_server.modules.users.UserJsonDataLoader;
import sk.upjs.ics.vulpix_server.modules.users.UserRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("e2e")
@Import(ITTestConfiguration.class)
public class ApplicationsIT {
  @Autowired private RestTestClient client;

  @Autowired private UserRepository userRepository;

  @Autowired private JdbcClient jdbc;
  @Autowired private UserJsonDataLoader seedLoader;

  private String ownerToken;
  private String otherToken;
  private UUID ownerId;

  @BeforeEach
  void resetDatabase() {
    // CASCADE also clears applications
    jdbc.sql("TRUNCATE TABLE users CASCADE").update();
    seedLoader.run();

    this.ownerToken = this.signIn("e2e-test1@test.test", "e2e-01-1234");
    this.otherToken = this.signIn("e2e-test2@test.test", "e2e-02-1234");
    this.ownerId = this.userRepository.findByEmail("e2e-test1@test.test").orElseThrow().id();
  }

  @Test
  void createApplication() {
    ApplicationDto app = this.create(this.ownerToken, "Game");

    assertThat(app.id()).isNotNull();
    assertThat(app.userId()).isEqualTo(this.ownerId);
    assertThat(app.name()).isEqualTo("Game");
    assertThat(app.protonVersion()).isEqualTo("GE-Proton10-1");
    assertThat(app.launchOptions()).isEqualTo("%command%");
    assertThat(app.playedSeconds()).isZero();
    assertThat(app.isPrivate()).isFalse();
  }

  @Test
  void createDtoValidation() {
    this.client
        .post()
        .uri("/api/applications")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .body(new CreateApplicationDto("", null, null))
        .exchange()
        .expectStatus()
        .isBadRequest();
  }

  @Test
  void createWithoutAuthHeader() {
    this.client
        .post()
        .uri("/api/applications")
        .contentType(MediaType.APPLICATION_JSON)
        .body(new CreateApplicationDto("Game", null, null))
        .exchange()
        .expectStatus()
        .isUnauthorized();
  }

  @Test
  void listReturnsOnlyOwnApplications() {
    ApplicationDto first = this.create(this.ownerToken, "First");
    ApplicationDto second = this.create(this.ownerToken, "Second");
    this.create(this.otherToken, "Other");

    assertThat(this.list(this.ownerToken))
        .extracting(ApplicationDto::id)
        .containsExactlyInAnyOrder(first.id(), second.id());
  }

  @Test
  void updateApplication() {
    ApplicationDto app = this.create(this.ownerToken, "Game");

    ApplicationDto updated =
        this.client
            .put()
            .uri("/api/applications/%s".formatted(app.id()))
            .contentType(MediaType.APPLICATION_JSON)
            .headers(headers -> headers.setBearerAuth(this.ownerToken))
            .body(new UpdateApplicationDto("Renamed", null, "-novid", true))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(ApplicationDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(updated).isNotNull();
    assertThat(updated.name()).isEqualTo("Renamed");
    assertThat(updated.protonVersion()).isNull();
    assertThat(updated.launchOptions()).isEqualTo("-novid");
    assertThat(updated.isPrivate()).isTrue();
  }

  @Test
  void updateOtherUsersApplication() {
    ApplicationDto app = this.create(this.ownerToken, "Game");

    this.client
        .put()
        .uri("/api/applications/%s".formatted(app.id()))
        .contentType(MediaType.APPLICATION_JSON)
        .headers(headers -> headers.setBearerAuth(this.otherToken))
        .body(new UpdateApplicationDto("Stolen", null, null, false))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.APPLICATION_NOT_FOUND.name());
  }

  @Test
  void privateApplicationIsHiddenFromOthers() {
    ApplicationDto publicApp = this.create(this.ownerToken, "Public");
    ApplicationDto privateApp = this.create(this.ownerToken, "Private");
    this.makePrivate(privateApp);

    // Public application is visible by id, private one is not
    this.client
        .get()
        .uri("/api/applications/%s".formatted(publicApp.id()))
        .headers(headers -> headers.setBearerAuth(this.otherToken))
        .exchange()
        .expectStatus()
        .isOk();
    this.assertNotFound(privateApp.id(), this.otherToken);

    assertThat(this.listByUser(this.otherToken))
        .extracting(ApplicationDto::id)
        .containsExactly(publicApp.id());
    assertThat(this.listByUser(this.ownerToken))
        .extracting(ApplicationDto::id)
        .containsExactlyInAnyOrder(publicApp.id(), privateApp.id());
  }

  @Test
  void listByUnknownUser() {
    this.client
        .get()
        .uri("/api/applications/users/%s".formatted(UUID.randomUUID()))
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.USER_NOT_FOUND.name());
  }

  @Test
  void deleteApplication() {
    ApplicationDto app = this.create(this.ownerToken, "Game");

    this.client
        .delete()
        .uri("/api/applications/%s".formatted(app.id()))
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .exchange()
        .expectStatus()
        .isNoContent();

    this.assertNotFound(app.id(), this.ownerToken);
    assertThat(this.list(this.ownerToken)).isEmpty();
  }

  @Test
  void deleteOtherUsersApplication() {
    ApplicationDto app = this.create(this.ownerToken, "Game");

    this.client
        .delete()
        .uri("/api/applications/%s".formatted(app.id()))
        .headers(headers -> headers.setBearerAuth(this.otherToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.APPLICATION_NOT_FOUND.name());

    assertThat(this.list(this.ownerToken)).hasSize(1);
  }

  private String signIn(String email, String password) {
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
    return tokens.accessToken();
  }

  private ApplicationDto create(String token, String name) {
    ApplicationDto app =
        this.client
            .post()
            .uri("/api/applications")
            .contentType(MediaType.APPLICATION_JSON)
            .headers(headers -> headers.setBearerAuth(token))
            .body(new CreateApplicationDto(name, "GE-Proton10-1", "%command%"))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(ApplicationDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(app).isNotNull();
    return app;
  }

  private void makePrivate(ApplicationDto app) {
    this.client
        .put()
        .uri("/api/applications/%s".formatted(app.id()))
        .contentType(MediaType.APPLICATION_JSON)
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .body(new UpdateApplicationDto(app.name(), app.protonVersion(), app.launchOptions(), true))
        .exchange()
        .expectStatus()
        .isOk();
  }

  private List<ApplicationDto> list(String token) {
    List<ApplicationDto> apps =
        this.client
            .get()
            .uri("/api/applications")
            .headers(headers -> headers.setBearerAuth(token))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(new ParameterizedTypeReference<List<ApplicationDto>>() {})
            .returnResult()
            .getResponseBody();

    assertThat(apps).isNotNull();
    return apps;
  }

  private List<ApplicationDto> listByUser(String token) {
    List<ApplicationDto> apps =
        this.client
            .get()
            .uri("/api/applications/users/%s".formatted(this.ownerId))
            .headers(headers -> headers.setBearerAuth(token))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(new ParameterizedTypeReference<List<ApplicationDto>>() {})
            .returnResult()
            .getResponseBody();

    assertThat(apps).isNotNull();
    return apps;
  }

  private void assertNotFound(UUID id, String token) {
    this.client
        .get()
        .uri("/api/applications/%s".formatted(id))
        .headers(headers -> headers.setBearerAuth(token))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.APPLICATION_NOT_FOUND.name());
  }
}
