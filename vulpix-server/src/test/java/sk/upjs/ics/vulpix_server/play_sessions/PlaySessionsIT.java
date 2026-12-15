package sk.upjs.ics.vulpix_server.play_sessions;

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
import sk.upjs.ics.dto.auth.SignInDto;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.dto.play_sessions.PlaySessionDto;
import sk.upjs.ics.dto.play_sessions.RecentActivityDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.ITTestConfiguration;
import sk.upjs.ics.vulpix_server.modules.play_sessions.PlaySessionService;
import sk.upjs.ics.vulpix_server.modules.users.UserJsonDataLoader;
import sk.upjs.ics.vulpix_server.modules.users.UserRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("e2e")
@Import(ITTestConfiguration.class)
public class PlaySessionsIT {
  @Autowired private RestTestClient client;

  @Autowired private PlaySessionService playSessionService;
  @Autowired private UserRepository userRepository;

  @Autowired private JdbcClient jdbc;
  @Autowired private UserJsonDataLoader seedLoader;

  private String ownerToken;
  private String otherToken;
  private UUID ownerId;

  @BeforeEach
  void resetDatabase() {
    // CASCADE also clears applications and play sessions
    jdbc.sql("TRUNCATE TABLE users CASCADE").update();
    seedLoader.run();

    this.ownerToken = this.signIn("e2e-test1@test.test", "e2e-01-1234");
    this.otherToken = this.signIn("e2e-test2@test.test", "e2e-02-1234");
    this.ownerId = this.userRepository.findByEmail("e2e-test1@test.test").orElseThrow().id();
  }

  @Test
  void startCreatesSession() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");

    PlaySessionDto session = this.start(app.id());

    assertThat(session.applicationId()).isEqualTo(app.id());
    assertThat(session.startedAt()).isNotNull();
    assertThat(session.finishedAt()).isNull();
  }

  @Test
  void startTwiceConflicts() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.start(app.id());

    this.client
        .post()
        .uri("/api/play-sessions/%s/start".formatted(app.id()))
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .exchange()
        .expectStatus()
        .isEqualTo(409)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.PLAY_SESSION_ALREADY_STARTED.name());
  }

  @Test
  void startOnOtherUsersApplication() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");

    this.client
        .post()
        .uri("/api/play-sessions/%s/start".formatted(app.id()))
        .headers(headers -> headers.setBearerAuth(this.otherToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.APPLICATION_NOT_FOUND.name());
  }

  @Test
  void startWithoutAuthHeader() {
    this.client
        .post()
        .uri("/api/play-sessions/%s/start".formatted(UUID.randomUUID()))
        .exchange()
        .expectStatus()
        .isUnauthorized();
  }

  @Test
  void pingActiveSession() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.start(app.id());

    this.client
        .post()
        .uri("/api/play-sessions/%s/ping".formatted(app.id()))
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .exchange()
        .expectStatus()
        .isNoContent();
  }

  @Test
  void pingWithoutSession() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");

    this.assertPingRejected(app.id());
  }

  @Test
  void finishAddsPlayedSeconds() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.start(app.id());
    this.moveSession(app.id(), "10 minutes", "0 seconds");

    PlaySessionDto finished = this.finish(app.id());

    assertThat(finished.finishedAt()).isNotNull();
    assertThat(this.getApplication(app.id()).playedSeconds()).isBetween(600L, 605L);
  }

  @Test
  void finishTwiceNotFound() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.start(app.id());
    this.finish(app.id());

    this.client
        .post()
        .uri("/api/play-sessions/%s/finish".formatted(app.id()))
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.PLAY_SESSION_NOT_FOUND.name());
  }

  @Test
  void staleSessionIsFinishedAtLastPing() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.start(app.id());
    // Client crashed an hour ago, after an hour of playing
    this.moveSession(app.id(), "2 hours", "1 hour");

    this.assertPingRejected(app.id());
    this.playSessionService.finishStale();

    assertThat(this.getApplication(app.id()).playedSeconds()).isEqualTo(3600L);
    this.start(app.id());
  }

  @Test
  void startFinishesStaleSession() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.start(app.id());
    this.moveSession(app.id(), "2 hours", "1 hour");

    this.start(app.id());

    assertThat(this.getApplication(app.id()).playedSeconds()).isEqualTo(3600L);
  }

  @Test
  void recentActivityGroupsByApplication() {
    ApplicationDto first = this.createApplication(this.ownerToken, "First");
    ApplicationDto second = this.createApplication(this.ownerToken, "Second");
    this.insertFinishedSession(first.id(), "3 days", "1 hour");
    this.insertFinishedSession(first.id(), "2 days", "30 minutes");
    this.insertFinishedSession(second.id(), "1 day", "15 minutes");
    // Older than 2 weeks, not part of recent activity
    this.insertFinishedSession(second.id(), "30 days", "5 hours");

    List<RecentActivityDto> recent = this.getRecent(this.ownerToken);

    assertThat(recent)
        .extracting(RecentActivityDto::applicationId)
        .containsExactly(second.id(), first.id());
    assertThat(recent.get(0).recentSeconds()).isEqualTo(15 * 60L);
    assertThat(recent.get(1).recentSeconds()).isEqualTo(90 * 60L);
  }

  @Test
  void recentActivityHidesPrivateApplications() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.insertFinishedSession(app.id(), "1 day", "1 hour");
    this.jdbc
        .sql("UPDATE applications SET is_private = TRUE WHERE id = :id")
        .param("id", app.id())
        .update();

    assertThat(this.getRecent(this.ownerToken)).hasSize(1);
    assertThat(this.getRecent(this.otherToken)).isEmpty();
  }

  @Test
  void currentActivityWhilePlaying() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.start(app.id());

    RecentActivityDto current =
        this.client
            .get()
            .uri("/api/play-sessions/%s/current".formatted(this.ownerId))
            .headers(headers -> headers.setBearerAuth(this.otherToken))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(RecentActivityDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(current).isNotNull();
    assertThat(current.applicationId()).isEqualTo(app.id());
    assertThat(current.name()).isEqualTo("Game");
  }

  @Test
  void currentActivityWhenNotPlaying() {
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.assertNotPlaying();

    this.start(app.id());
    this.finish(app.id());
    this.assertNotPlaying();

    this.start(app.id());
    this.moveSession(app.id(), "2 hours", "1 hour");
    this.assertNotPlaying();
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

  private ApplicationDto createApplication(String token, String name) {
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

  private ApplicationDto getApplication(UUID id) {
    ApplicationDto app =
        this.client
            .get()
            .uri("/api/applications/%s".formatted(id))
            .headers(headers -> headers.setBearerAuth(this.ownerToken))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(ApplicationDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(app).isNotNull();
    return app;
  }

  private PlaySessionDto start(UUID applicationId) {
    PlaySessionDto session =
        this.client
            .post()
            .uri("/api/play-sessions/%s/start".formatted(applicationId))
            .headers(headers -> headers.setBearerAuth(this.ownerToken))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(PlaySessionDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(session).isNotNull();
    return session;
  }

  private PlaySessionDto finish(UUID applicationId) {
    PlaySessionDto session =
        this.client
            .post()
            .uri("/api/play-sessions/%s/finish".formatted(applicationId))
            .headers(headers -> headers.setBearerAuth(this.ownerToken))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(PlaySessionDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(session).isNotNull();
    return session;
  }

  private List<RecentActivityDto> getRecent(String token) {
    List<RecentActivityDto> recent =
        this.client
            .get()
            .uri("/api/play-sessions/%s/recent".formatted(this.ownerId))
            .headers(headers -> headers.setBearerAuth(token))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(new ParameterizedTypeReference<List<RecentActivityDto>>() {})
            .returnResult()
            .getResponseBody();

    assertThat(recent).isNotNull();
    return recent;
  }

  private void assertPingRejected(UUID applicationId) {
    this.client
        .post()
        .uri("/api/play-sessions/%s/ping".formatted(applicationId))
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.PLAY_SESSION_NOT_FOUND.name());
  }

  private void assertNotPlaying() {
    this.client
        .get()
        .uri("/api/play-sessions/%s/current".formatted(this.ownerId))
        .headers(headers -> headers.setBearerAuth(this.otherToken))
        .exchange()
        .expectStatus()
        .isNoContent();
  }

  private void moveSession(UUID applicationId, String startedAgo, String lastPingAgo) {
    this.jdbc
        .sql(
            """
            UPDATE play_sessions
            SET started_at = now() - CAST(:started AS INTERVAL),
                last_ping_at = now() - CAST(:last_ping AS INTERVAL)
            WHERE application_id = :application_id AND finished_at IS NULL
            """)
        .param("started", startedAgo)
        .param("last_ping", lastPingAgo)
        .param("application_id", applicationId)
        .update();
  }

  private void insertFinishedSession(UUID applicationId, String startedAgo, String duration) {
    this.jdbc
        .sql(
            """
            INSERT INTO play_sessions(application_id, started_at, last_ping_at, finished_at)
            VALUES (
                :application_id,
                now() - CAST(:started AS INTERVAL),
                now() - CAST(:started AS INTERVAL) + CAST(:duration AS INTERVAL),
                now() - CAST(:started AS INTERVAL) + CAST(:duration AS INTERVAL)
            )
            """)
        .param("application_id", applicationId)
        .param("started", startedAgo)
        .param("duration", duration)
        .update();
  }
}
