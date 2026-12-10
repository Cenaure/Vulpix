package sk.upjs.ics.vulpix_server.chats;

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
import sk.upjs.ics.dto.chat.ChatDto;
import sk.upjs.ics.dto.chat.CreateMessageDto;
import sk.upjs.ics.dto.chat.MessageDto;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.ITTestConfiguration;
import sk.upjs.ics.vulpix_server.modules.users.UserJsonDataLoader;
import sk.upjs.ics.vulpix_server.modules.users.UserRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("e2e")
@Import(ITTestConfiguration.class)
public class ChatsIT {
    @Autowired private RestTestClient client;

    @Autowired private UserRepository userRepository;

    @Autowired private JdbcClient jdbc;
    @Autowired private UserJsonDataLoader seedLoader;

    private String firstUserToken;
    private String secondUserToken;
    private String thirdUserToken;
    private UUID firstUserId;
    private UUID secondUserId;

    @BeforeEach
    void resetDatabase() {
        // CASCADE also clears friendships, chats and messages
        jdbc.sql("TRUNCATE TABLE users CASCADE").update();
        seedLoader.run();

        this.firstUserToken = this.signIn("e2e-test1@test.test", "e2e-01-1234");
        this.secondUserToken = this.signIn("e2e-test2@test.test", "e2e-02-1234");
        this.thirdUserToken = this.signIn("e2e-test3@test.test", "e2e-03-1234");
        this.firstUserId = this.userRepository.findByEmail("e2e-test1@test.test").orElseThrow().id();
        this.secondUserId = this.userRepository.findByEmail("e2e-test2@test.test").orElseThrow().id();
    }

    // region: # Messages

    @Test
    void sendMessageCreatesChatForBoth() {
        this.makeFriends();

        MessageDto sent = this.sendMessage(this.firstUserToken, this.secondUserId, "ahoj");
        assertThat(sent.authorId()).isEqualTo(this.firstUserId);
        assertThat(sent.content()).isEqualTo("ahoj");
        assertThat(sent.sentAt()).isNotNull();

        List<ChatDto> firstChats = this.getChats(this.firstUserToken);
        assertThat(firstChats).hasSize(1);
        assertThat(firstChats.get(0).friendId()).isEqualTo(this.secondUserId);
        assertThat(firstChats.get(0).username()).isEqualTo("e2e-02");
        assertThat(firstChats.get(0).id()).isEqualTo(sent.chatId());

        List<ChatDto> secondChats = this.getChats(this.secondUserToken);
        assertThat(secondChats).hasSize(1);
        assertThat(secondChats.get(0).friendId()).isEqualTo(this.firstUserId);

        assertThat(secondChats.get(0).id()).isEqualTo(sent.chatId());
    }

    @Test
    void messagesAreOldestFirst() {
        this.makeFriends();
        this.sendMessage(this.firstUserToken, this.secondUserId, "one");
        this.sendMessage(this.secondUserToken, this.firstUserId, "two");
        this.sendMessage(this.firstUserToken, this.secondUserId, "three");

        assertThat(this.getMessages(this.secondUserToken, this.firstUserId, ""))
                .extracting(MessageDto::content)
                .containsExactly("one", "two", "three");
    }

    @Test
    void pagingWithBeforeReturnsOlderMessages() {
        this.makeFriends();
        this.sendMessage(this.firstUserToken, this.secondUserId, "one");
        this.sendMessage(this.firstUserToken, this.secondUserId, "two");
        MessageDto newest = this.sendMessage(this.firstUserToken, this.secondUserId, "three");

        assertThat(this.getMessages(this.firstUserToken, this.secondUserId, "?limit=2"))
                .extracting(MessageDto::content)
                .containsExactly("two", "three");
        assertThat(
                this.getMessages(
                        this.firstUserToken, this.secondUserId, "?before=%s&limit=1".formatted(newest.id())))
                .extracting(MessageDto::content)
                .containsExactly("two");
    }

    @Test
    void limitIsClamped() {
        this.makeFriends();
        this.sendMessage(this.firstUserToken, this.secondUserId, "one");
        this.sendMessage(this.firstUserToken, this.secondUserId, "two");

        assertThat(this.getMessages(this.firstUserToken, this.secondUserId, "?limit=0")).hasSize(1);
        assertThat(this.getMessages(this.firstUserToken, this.secondUserId, "?limit=500")).hasSize(2);
    }

    @Test
    void noChatYetReturnsEmpty() {
        this.makeFriends();

        assertThat(this.getChats(this.firstUserToken)).isEmpty();
        assertThat(this.getMessages(this.firstUserToken, this.secondUserId, "")).isEmpty();

        this.markRead(this.firstUserToken, this.secondUserId);
    }

    @Test
    void blankMessage() {
        this.makeFriends();
        this.assertSendStatus(this.firstUserToken, this.secondUserId, "   ", 400);
    }

    @Test
    void tooLongMessage() {
        this.makeFriends();
        this.assertSendStatus(this.firstUserToken, this.secondUserId, "a".repeat(1001), 400);
        this.assertSendStatus(this.firstUserToken, this.secondUserId, "a".repeat(1000), 201);
    }

    // endregion: # Messages

    // region: # Unread

    @Test
    void onlyFriendsMessagesAreUnread() {
        this.makeFriends();
        this.sendMessage(this.firstUserToken, this.secondUserId, "one");
        this.sendMessage(this.firstUserToken, this.secondUserId, "two");

        assertThat(this.getChats(this.firstUserToken).get(0).unreadMessages()).isZero();
        assertThat(this.getChats(this.secondUserToken).get(0).unreadMessages()).isEqualTo(2);
    }

    @Test
    void markReadResetsOnlyOwnUnread() {
        this.makeFriends();
        this.sendMessage(this.firstUserToken, this.secondUserId, "one");
        this.sendMessage(this.secondUserToken, this.firstUserId, "two");

        this.markRead(this.secondUserToken, this.firstUserId);

        assertThat(this.getChats(this.secondUserToken).get(0).unreadMessages()).isZero();
        assertThat(this.getChats(this.firstUserToken).get(0).unreadMessages()).isEqualTo(1);

        this.sendMessage(this.firstUserToken, this.secondUserId, "three");
        assertThat(this.getChats(this.secondUserToken).get(0).unreadMessages()).isEqualTo(1);
    }

    // endregion: # Unread

    // region: # Access

    @Test
    void nonFriendCannotChat() {
        this.makeFriends();

        this.assertSendError(this.thirdUserToken, this.firstUserId, 403, ApiExceptionCodes.NOT_FRIENDS);
        this.client
                .get()
                .uri("/api/chats/%s/messages".formatted(this.firstUserId))
                .headers(headers -> headers.setBearerAuth(this.thirdUserToken))
                .exchange()
                .expectStatus()
                .isForbidden()
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo(ApiExceptionCodes.NOT_FRIENDS.name());
    }

    @Test
    void pendingRequestIsNotEnough() {
        this.sendRequest(this.firstUserToken, this.secondUserId);

        this.assertSendError(
                this.firstUserToken, this.secondUserId, 403, ApiExceptionCodes.NOT_FRIENDS);
    }

    @Test
    void chatWithYourself() {
        this.assertSendError(this.firstUserToken, this.firstUserId, 403, ApiExceptionCodes.NOT_FRIENDS);
    }

    @Test
    void chatWithUnknownUser() {
        this.assertSendError(
                this.firstUserToken, UUID.randomUUID(), 404, ApiExceptionCodes.USER_NOT_FOUND);
    }

    @Test
    void chatsWithoutAuthHeader() {
        this.client.get().uri("/api/chats").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void deactivatedFriendChatIsHidden() {
        this.makeFriends();
        this.sendMessage(this.firstUserToken, this.secondUserId, "ahoj");
        this.jdbc
                .sql("UPDATE users SET deactivated_at = now() WHERE id = :id")
                .param("id", this.secondUserId)
                .update();

        assertThat(this.getChats(this.firstUserToken)).isEmpty();
    }

    // endregion: # Access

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

        List<IncomingFriendshipDto> incoming =
                this.client
                        .get()
                        .uri("/api/friendships/requests/incoming")
                        .headers(headers -> headers.setBearerAuth(this.secondUserToken))
                        .exchange()
                        .expectStatus()
                        .isOk()
                        .expectBody(new ParameterizedTypeReference<List<IncomingFriendshipDto>>() {})
                        .returnResult()
                        .getResponseBody();
        assertThat(incoming).isNotNull();

        this.client
                .post()
                .uri("/api/friendships/requests/%s/accept".formatted(incoming.get(0).friendshipId()))
                .headers(headers -> headers.setBearerAuth(this.secondUserToken))
                .exchange()
                .expectStatus()
                .isNoContent();
    }

    private MessageDto sendMessage(String token, UUID friendId, String content) {
        MessageDto message =
                this.client
                        .post()
                        .uri("/api/chats/%s/messages".formatted(friendId))
                        .headers(headers -> headers.setBearerAuth(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new CreateMessageDto(content))
                        .exchange()
                        .expectStatus()
                        .isCreated()
                        .expectBody(MessageDto.class)
                        .returnResult()
                        .getResponseBody();

        assertThat(message).isNotNull();
        return message;
    }

    private List<ChatDto> getChats(String token) {
        List<ChatDto> chats =
                this.client
                        .get()
                        .uri("/api/chats")
                        .headers(headers -> headers.setBearerAuth(token))
                        .exchange()
                        .expectStatus()
                        .isOk()
                        .expectBody(new ParameterizedTypeReference<List<ChatDto>>() {})
                        .returnResult()
                        .getResponseBody();

        assertThat(chats).isNotNull();
        return chats;
    }

    private List<MessageDto> getMessages(String token, UUID friendId, String query) {
        List<MessageDto> messages =
                this.client
                        .get()
                        .uri("/api/chats/%s/messages%s".formatted(friendId, query))
                        .headers(headers -> headers.setBearerAuth(token))
                        .exchange()
                        .expectStatus()
                        .isOk()
                        .expectBody(new ParameterizedTypeReference<List<MessageDto>>() {})
                        .returnResult()
                        .getResponseBody();

        assertThat(messages).isNotNull();
        return messages;
    }

    private void markRead(String token, UUID friendId) {
        this.client
                .post()
                .uri("/api/chats/%s/read".formatted(friendId))
                .headers(headers -> headers.setBearerAuth(token))
                .exchange()
                .expectStatus()
                .isNoContent();
    }

    private void assertSendStatus(String token, UUID friendId, String content, int status) {
        this.client
                .post()
                .uri("/api/chats/%s/messages".formatted(friendId))
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateMessageDto(content))
                .exchange()
                .expectStatus()
                .isEqualTo(status);
    }

    private void assertSendError(
            String token, UUID friendId, int status, ApiExceptionCodes code) {
        this.client
                .post()
                .uri("/api/chats/%s/messages".formatted(friendId))
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateMessageDto("hi"))
                .exchange()
                .expectStatus()
                .isEqualTo(status)
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo(code.name());
    }
}