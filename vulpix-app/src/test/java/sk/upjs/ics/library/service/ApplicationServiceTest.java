package sk.upjs.ics.library.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.library.dao.ApplicationDao;
import sk.upjs.ics.util.http.ApiException;

@ExtendWith(MockitoExtension.class)
public class ApplicationServiceTest {
  @Mock ApplicationDao appDao;
  @Mock SessionStore sessionStore;
  @InjectMocks ApplicationService service;

  private final UUID myId = UUID.randomUUID();

  private ApplicationDto game(UUID owner) {
    return new ApplicationDto(
        UUID.randomUUID(), owner, "game", 0L, null, null, null, false, null, null, Instant.now());
  }

  private void loggedIn() {
    when(sessionStore.requireUserProfile())
        .thenReturn(new UserProfileDto(myId, "me", "me@test.test", null, Instant.now(), null));
  }

  @Test
  void getAllBYUserForMELoadsOwnLibrary() {
    loggedIn();
    List<ApplicationDto> mine = List.of(game(myId));
    when(appDao.get()).thenReturn(mine);

    assertEquals(mine, service.getAllByUser(myId));
    verify(appDao, never()).getByUser(any());
  }

  @Test
  void getAllByUserForOtherUsrLOadsTheirPublicGames() {
    loggedIn();
    UUID other = UUID.randomUUID();
    List<ApplicationDto> theirs = List.of(game(other));
    when(appDao.getByUser(other)).thenReturn(theirs);
    assertEquals(theirs, service.getAllByUser(other));
    verify(appDao, never()).get();
  }

  @Test
  void getByIDFoundReturnsGame() {
    ApplicationDto game = game(myId);
    when(appDao.getById(game.id())).thenReturn(game);
    assertEquals(Optional.of(game), service.getById(game.id()));
  }

  @Test
  void getBYId404ReturnsEmpty() {
    UUID id = UUID.randomUUID();
    when(appDao.getById(id)).thenThrow(new ApiException(404, null));
    assertTrue(service.getById(id).isEmpty());
  }

  @Test
  void getBYIdOtherErrorsAreRethrown() {
    UUID id = UUID.randomUUID();
    when(appDao.getById(id)).thenThrow(new ApiException(500, null));

    ApiException e = assertThrows(ApiException.class, () -> service.getById(id));
    assertEquals(500, e.getStatus());
  }
}
