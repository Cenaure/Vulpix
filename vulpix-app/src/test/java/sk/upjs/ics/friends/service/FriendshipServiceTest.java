package sk.upjs.ics.friends.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.friends.dao.FriendshipDao;
import sk.upjs.ics.profile.dao.UserDao;
import sk.upjs.ics.util.http.ApiException;

@ExtendWith(MockitoExtension.class)
public class FriendshipServiceTest {
  @Mock FriendshipDao friendshipDao;
  @Mock UserDao userDao;
  @Mock SessionStore sessionStore;
  @InjectMocks FriendshipService service;

  private final UUID myId = UUID.randomUUID();
  private final UserDto other = new UserDto(UUID.randomUUID(), "other", null, Instant.now());

  private void loggedIn() {
    when(sessionStore.requireUserProfile())
        .thenReturn(new UserProfileDto(myId, "me", "me@test.test", null, Instant.now(), null));
  }

  @Test
  void sendRequestTrinmsUsernameAndSendsToFoundUser() {
    loggedIn();
    when(userDao.search("other")).thenReturn(Optional.of(other));

    UserDto result = service.sendRequest(" other    ");

    assertEquals(other, result);
    verify(friendshipDao).sendRequest(other.id());
  }

  @Test
  void sendRequestToUnknownUserThrows404AndSendNothing() {
    when(userDao.search("none")).thenReturn(Optional.empty());
    ApiException e = assertThrows(ApiException.class, () -> service.sendRequest("none"));

    assertEquals(404, e.getStatus());
    assertEquals(ApiExceptionCodes.USER_NOT_FOUND, e.getCode());
    verify(friendshipDao, never()).sendRequest(any());
  }

  @Test
  void sendRequestToMyselfThrows400() {
    loggedIn();
    UserDto me = new UserDto(myId, "me", null, Instant.now());
    when(userDao.search("me")).thenReturn(Optional.of(me));

    ApiException e = assertThrows(ApiException.class, () -> service.sendRequest("me"));
    assertEquals(400, e.getStatus());
    assertEquals(ApiExceptionCodes.CANNOT_FRIEND_YOURSELF, e.getCode());
    verify(friendshipDao, never()).sendRequest(any());
  }

  @Test
  void acceptDeclineRemovePassCorrectIdToDao() {
    UUID friendshipId = UUID.randomUUID();
    var request = new IncomingFriendshipDto(other.id(), "other", null, friendshipId);

    service.accept(request);
    service.decline(request);
    service.remove(other);

    verify(friendshipDao).acceptRequest(friendshipId);
    verify(friendshipDao).declineRequest(friendshipId);
    verify(friendshipDao).removeFriend(other.id());
  }

  @Test
  void EmptyQuerryMatchesEveryone() {
    assertTrue(FriendshipService.matches(other, null));
    assertTrue(FriendshipService.matches(other, "  "));
  }

  @Test
  void matchesIsCaseInsensitiveAndTrimmed() {
    assertTrue(FriendshipService.matches(other, "OtH   "));
    assertFalse(FriendshipService.matches(other, "false"));
  }
}
