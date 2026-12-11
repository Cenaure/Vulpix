package sk.upjs.ics.play.dao;

import java.util.List;
import java.util.UUID;
import sk.upjs.ics.dto.play_sessions.PlaySessionDto;
import sk.upjs.ics.dto.play_sessions.RecentActivityDto;

public interface PlaySessionDao {
  PlaySessionDto start(UUID applicationId);

  void ping(UUID applicationId);

  PlaySessionDto finish(UUID applicationId);

  List<RecentActivityDto> getRecent(UUID userId);

  RecentActivityDto getCurrent(UUID userId);
  ;
}
