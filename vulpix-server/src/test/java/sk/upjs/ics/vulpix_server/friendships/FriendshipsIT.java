package sk.upjs.ics.vulpix_server.friendships;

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
import sk.upjs.ics.dto.auth.SignInDto;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.ITTestConfiguration;
import sk.upjs.ics.vulpix_server.modules.users.UserJsonDataLoader;
import sk.upjs.ics.vulpix_server.modules.users.UserRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("e2e")
@Import(ITTestConfiguration.class)
public class FriendshipsIT {
  @Autowired private RestTestClient client;

  @Autowired private UserRepository userRepository;

  @Autowired private JdbcClient jdbc;
  @Autowired private UserJsonDataLoader seedLoader;

  private String firstUserToken;
  private String secondUserToken;
  private UUID firstUserId;
  private UUID secondUserId;

  @BeforeEach
  void resetDatabase() {
    // CASCADE also clears friendships
    jdbc.sql("TRUNCATE TABLE users CASCADE").update();
    seedLoader.run();

    this.firstUserToken = this.signIn("e2e-test1@test.test", "e2e-01-1234");
    this.secondUserToken = this.signIn("e2e-test2@test.test", "e2e-02-1234");
    this.firstUserId = this.userRepository.findByEmail("e2e-test1@test.test").orElseThrow().id();
    this.secondUserId = this.userRepository.findByEmail("e2e-test2@test.test").orElseThrow().id();
  }

  // region: # Requests

  @Test
  void sendRequestShowsUpAsIncoming() {
    this.sendRequest(this.firstUserToken, this.secondUserId);

    List<IncomingFriendshipDto> incoming = this.getIncoming(this.secondUserToken);
    assertThat(incoming).hasSize(1);
    assertThat(incoming.get(0).from_user()).isEqualTo(this.firstUserId);
    assertThat(incoming.get(0).username()).isEqualTo("e2e-01");

    assertThat(this.getIncoming(this.firstUserToken)).isEmpty();
    assertThat(this.getFriends(this.firstUserToken)).isEmpty();
  }

  @Test
  void sendRequestToYourself() {
    this.client
        .post()
        .uri("/api/friendships/requests/%s".formatted(this.firstUserId))
        .headers(headers -> headers.setBearerAuth(this.firstUserToken))
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.CANNOT_FRIEND_YOURSELF.name());
  }

  @Test
  void sendRequestToUnknownUser() {
    this.client
        .post()
        .uri("/api/friendships/requests/%s".formatted(UUID.randomUUID()))
        .headers(headers -> headers.setBearerAuth(this.firstUserToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.USER_NOT_FOUND.name());
  }

  @Test
  void sendRequestTwiceConflicts() {
    this.sendRequest(this.firstUserToken, this.secondUserId);

    this.assertRequestConflicts(this.firstUserToken, this.secondUserId);
    // Reverse direction is the same friendship
    this.assertRequestConflicts(this.secondUserToken, this.firstUserId);
  }

  @Test
  void sendRequestWithoutAuthHeader() {
    this.client
        .post()
        .uri("/api/friendships/requests/%s".formatted(this.secondUserId))
        .exchange()
        .expectStatus()
        .isUnauthorized();
  }

  @Test
  void acceptMakesBothFriends() {
    this.sendRequest(this.firstUserToken, this.secondUserId);
    UUID friendshipId = this.getIncoming(this.secondUserToken).get(0).friendshipId();

    this.client
        .post()
        .uri("/api/friendships/requests/%s/accept".formatted(friendshipId))
        .headers(headers -> headers.setBearerAuth(this.secondUserToken))
        .exchange()
        .expectStatus()
        .isNoContent();

    assertThat(this.getFriends(this.firstUserToken))
        .extracting(UserDto::id)
        .containsExactly(this.secondUserId);
    assertThat(this.getFriends(this.secondUserToken))
        .extracting(UserDto::id)
        .containsExactly(this.firstUserId);
    assertThat(this.getIncoming(this.secondUserToken)).isEmpty();
  }

  @Test
  void senderCannotAcceptOwnRequest() {
    this.sendRequest(this.firstUserToken, this.secondUserId);
    UUID friendshipId = this.getIncoming(this.secondUserToken).get(0).friendshipId();

    this.client
        .post()
        .uri("/api/friendships/requests/%s/accept".formatted(friendshipId))
        .headers(headers -> headers.setBearerAuth(this.firstUserToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.FRIEND_REQUEST_NOT_FOUND.name());
  }

  @Test
  void declineRemovesRequest() {
    this.sendRequest(this.firstUserToken, this.secondUserId);
    UUID friendshipId = this.getIncoming(this.secondUserToken).get(0).friendshipId();

    this.client
        .delete()
        .uri("/api/friendships/requests/%s".formatted(friendshipId))
        .headers(headers -> headers.setBearerAuth(this.secondUserToken))
        .exchange()
        .expectStatus()
        .isNoContent();

    assertThat(this.getIncoming(this.secondUserToken)).isEmpty();
    assertThat(this.getFriends(this.secondUserToken)).isEmpty();
    // Alice can send a new request after being declined
    this.sendRequest(this.firstUserToken, this.secondUserId);
  }

  @Test
  void declineUnknownRequest() {
    this.client
        .delete()
        .uri("/api/friendships/requests/%s".formatted(UUID.randomUUID()))
        .headers(headers -> headers.setBearerAuth(this.secondUserToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.FRIEND_REQUEST_NOT_FOUND.name());
  }

  // endregion: # Requests

  // region: # Friends

  @Test
  void removeFriend() {
    this.makeFriends();

    // Either side can remove, regardless of who sent the request
    this.client
        .delete()
        .uri("/api/friendships/%s".formatted(this.firstUserId))
        .headers(headers -> headers.setBearerAuth(this.secondUserToken))
        .exchange()
        .expectStatus()
        .isNoContent();

    assertThat(this.getFriends(this.firstUserToken)).isEmpty();
    assertThat(this.getFriends(this.secondUserToken)).isEmpty();
  }

  @Test
  void removeNonFriend() {
    this.client
        .delete()
        .uri("/api/friendships/%s".formatted(this.secondUserId))
        .headers(headers -> headers.setBearerAuth(this.firstUserToken))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.FRIENDSHIP_NOT_FOUND.name());
  }

  @Test
  void deactivatedFriendIsHidden() {
    this.makeFriends();
    this.jdbc
        .sql("UPDATE users SET deactivated_at = now() WHERE id = :id")
        .param("id", this.secondUserId)
        .update();

    assertThat(this.getFriends(this.firstUserToken)).isEmpty();
  }

  // endregion: # Friends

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

  private void sendRequest(String token, UUID toUserId) {
    this.client
        .post()
        .uri("/api/friendships/requests/%s".formatted(toUserId))
        .headers(headers -> headers.setBearerAuth(token))
        .exchange()
        .expectStatus()
        .isCreated();
  }

  private void makeFriends() {
    this.sendRequest(this.firstUserToken, this.secondUserId);
    UUID friendshipId = this.getIncoming(this.secondUserToken).get(0).friendshipId();

    this.client
        .post()
        .uri("/api/friendships/requests/%s/accept".formatted(friendshipId))
        .headers(headers -> headers.setBearerAuth(this.secondUserToken))
        .exchange()
        .expectStatus()
        .isNoContent();
  }

  private List<UserDto> getFriends(String token) {
    List<UserDto> friends =
        this.client
            .get()
            .uri("/api/friendships")
            .headers(headers -> headers.setBearerAuth(token))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(new ParameterizedTypeReference<List<UserDto>>() {})
            .returnResult()
            .getResponseBody();

    assertThat(friends).isNotNull();
    return friends;
  }

  private List<IncomingFriendshipDto> getIncoming(String token) {
    List<IncomingFriendshipDto> incoming =
        this.client
            .get()
            .uri("/api/friendships/requests/incoming")
            .headers(headers -> headers.setBearerAuth(token))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(new ParameterizedTypeReference<List<IncomingFriendshipDto>>() {})
            .returnResult()
            .getResponseBody();

    assertThat(incoming).isNotNull();
    return incoming;
  }

  private void assertRequestConflicts(String token, UUID toUserId) {
    this.client
        .post()
        .uri("/api/friendships/requests/%s".formatted(toUserId))
        .headers(headers -> headers.setBearerAuth(token))
        .exchange()
        .expectStatus()
        .isEqualTo(409)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.FRIENDSHIP_ALREADY_EXISTS.name());
  }
}
