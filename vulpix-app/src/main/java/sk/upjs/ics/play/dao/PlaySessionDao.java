package sk.upjs.ics.play.dao;

import java.util.UUID;
import sk.upjs.ics.dto.play_sessions.PlaySessionDto;

public interface PlaySessionDao {
  PlaySessionDto start(UUID applicationId);

  void ping(UUID applicationId);

  PlaySessionDto finish(UUID applicationId);
}
