package sk.upjs.ics.vulpix_server.modules.play_sessions.entities;

import java.time.Instant;
import java.util.UUID;
import sk.upjs.ics.dto.play_sessions.PlaySessionDto;

public record PlaySession(
    UUID id, UUID applicationId, Instant startedAt, Instant lastPingAt, Instant finishedAt) {
  public PlaySessionDto toPlaySessionDto() {
    return new PlaySessionDto(this.id, this.applicationId, this.startedAt, this.finishedAt);
  }
}
