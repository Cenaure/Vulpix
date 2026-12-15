package sk.upjs.ics.play.dao;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.play_sessions.PlaySessionDto;
import sk.upjs.ics.dto.play_sessions.RecentActivityDto;
import sk.upjs.ics.util.http.Http;

@Component
@RequiredArgsConstructor
public class RestPlaySessionDao implements PlaySessionDao {
  private final Http http;

  @Override
  public PlaySessionDto start(UUID applicationId) {
    return http.post("/play-sessions/" + applicationId + "/start", PlaySessionDto.class);
  }

  @Override
  public void ping(UUID applicationId) {
    http.post("/play-sessions/" + applicationId + "/ping");
  }

  @Override
  public PlaySessionDto finish(UUID applicationId) {
    return http.post("/play-sessions/" + applicationId + "/finish", PlaySessionDto.class);
  }

  @Override
  public List<RecentActivityDto> getRecent(UUID userId) {
    return Arrays.asList(
        http.get("/play-sessions/" + userId + "/recent", RecentActivityDto[].class));
  }

  @Override
  public RecentActivityDto getCurrent(UUID userId) {
    return http.get("/play-sessions/" + userId + "/current", RecentActivityDto.class);
  }
}
