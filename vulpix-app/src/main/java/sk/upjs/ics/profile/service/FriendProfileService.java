package sk.upjs.ics.profile.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.play_sessions.RecentActivityDto;
import sk.upjs.ics.library.dao.ApplicationDao;
import sk.upjs.ics.play.dao.PlaySessionDao;

@Component
@RequiredArgsConstructor
public class FriendProfileService {
  private final ApplicationDao applicationDao;
  private final PlaySessionDao playSessionDao;

  public record FriendProfile(
      List<ApplicationDto> games,
      List<RecentActivityDto> recentActivities,
      Optional<RecentActivityDto> playingNow) {
    public long totalSeconds() {
      return games.stream().mapToLong(g -> orZero(g.playedSeconds())).sum();
    }

    public long recentSeconds() {
      return recentActivities.stream().mapToLong(r -> orZero(r.recentSeconds())).sum();
    }
  }

  public FriendProfile load(UUID userId) {
    return new FriendProfile(
        applicationDao.getByUser(userId),
        playSessionDao.getRecent(userId),
        Optional.ofNullable(playSessionDao.getCurrent(userId)));
  }

  public static boolean matches(ApplicationDto game, String querry) {
    if (querry == null || querry.isBlank()) return true;
    return game.name().toLowerCase().contains(querry.trim().toLowerCase());
  }

  private static long orZero(Long value) {
    return value == null ? 0 : value;
  }
}
