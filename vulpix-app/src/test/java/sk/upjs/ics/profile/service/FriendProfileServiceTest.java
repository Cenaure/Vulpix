package sk.upjs.ics.profile.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.play_sessions.RecentActivityDto;
import sk.upjs.ics.library.dao.ApplicationDao;
import sk.upjs.ics.play.dao.PlaySessionDao;

@ExtendWith(MockitoExtension.class)
public class FriendProfileServiceTest {
  @Mock ApplicationDao applicationDao;
  @Mock PlaySessionDao playSessionDao;
  @InjectMocks FriendProfileService service;

  private final UUID friendId = UUID.randomUUID();

  private ApplicationDto game(String name, long seconds) {
    return new ApplicationDto(
        UUID.randomUUID(),
        friendId,
        name,
        seconds,
        null,
        null,
        null,
        false,
        null,
        null,
        Instant.now());
  }

  private RecentActivityDto activity(String name, Long recentSeconds) {
    return new RecentActivityDto(UUID.randomUUID(), name, null, 0L, Instant.now(), recentSeconds);
  }

  @Test
  void loadSumsPlaytimeAndRecentActivity() {
    when(applicationDao.getByUser(friendId)).thenReturn(List.of(game("A", 3600), game("B", 600)));
    when(playSessionDao.getRecent(friendId))
        .thenReturn(List.of(activity("A", 1200L), activity("B", null)));

    var profile = service.load(friendId);

    assertEquals(4200, profile.totalSeconds());
    assertEquals(1200, profile.recentSeconds());
    assertTrue(profile.playingNow().isEmpty());
  }

  @Test
  void loadCurrentActivityBecomesPlayingNow() {
    var now = activity("Hollow", 60L);
    when(applicationDao.getByUser(friendId)).thenReturn(List.of());
    when(playSessionDao.getRecent(friendId)).thenReturn(List.of());
    when(playSessionDao.getCurrent(friendId)).thenReturn(now);

    assertEquals(now, service.load(friendId).playingNow().orElseThrow());
  }

  @Test
  void matchesFiltersByNameIgnoringCase() {
    assertTrue(FriendProfileService.matches(game("Hollow Knight", 0), " hollow "));
    assertTrue(FriendProfileService.matches(game("Hollow Knight", 0), ""));
    assertFalse(FriendProfileService.matches(game("Hollow Knight", 0), "false"));
  }
}
