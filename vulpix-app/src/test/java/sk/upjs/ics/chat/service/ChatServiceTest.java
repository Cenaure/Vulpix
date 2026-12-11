package sk.upjs.ics.chat.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.chat.dao.ChatDao;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.dto.chat.MessageDto;
import sk.upjs.ics.dto.user.UserDto;

@ExtendWith(MockitoExtension.class)
public class ChatServiceTest {

  @Mock ChatDao chatDao;
  @Mock SessionStore sessionStore;
  @InjectMocks ChatService service;

  private final UUID myID = UUID.randomUUID();
  private final UserDto friend = new UserDto(UUID.randomUUID(), "friend", null, Instant.now());

  private MessageDto message(UUID authorID) {
    return new MessageDto(UUID.randomUUID(), UUID.randomUUID(), authorID, "test", Instant.now());
  }

  @Test
  void canSendRejectsNullBlancAndTooLong() {
    assertFalse(ChatService.canSend(null));
    assertFalse(ChatService.canSend("   "));
    assertFalse(ChatService.canSend("a".repeat(ChatService.MAX_LENGTH + 1)));
  }

  @Test
  void canSendAcceptsUpToMAxLengthAfterTrim() {
    assertTrue(ChatService.canSend("hello"));
    assertTrue(ChatService.canSend(" " + "a".repeat(ChatService.MAX_LENGTH) + "   "));
  }

  @Test
  void sendTrimsContent() {
    service.send(friend, " test ");
    verify(chatDao).sendMessage(friend.id(), "test");
  }

  @Test
  void getLatestMessagesRequestsFirstPage() {
    service.getLatestMessages(friend);
    verify(chatDao).getMessages(friend.id(), null, ChatService.PAGE_SIZE);
  }

  @Test
  void getOlderMessagesPagesFromOldestMessage() {
    MessageDto oldest = message(myID);
    service.getOlderMessages(friend, oldest);
    verify(chatDao).getMessages(friend.id(), oldest.id(), ChatService.PAGE_SIZE);
  }

  @Test
  void isMineComparesAuthorWithLoggedUser() {
    when(sessionStore.requireUserProfile())
        .thenReturn(new UserProfileDto(myID, "me", "me@test.test", null, Instant.now(), null));

    assertTrue(service.isMine(message(myID)));
    assertFalse(service.isMine(message(friend.id())));
  }
}
