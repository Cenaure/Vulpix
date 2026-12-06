package sk.upjs.ics.vulpix_server.modules.play_sessions.entities;

import java.time.Instant;
import java.util.UUID;
import sk.upjs.ics.dto.play_sessions.RecentActivityDto;

public record RecentActivity(
    UUID applicationId,
    String name,
    UUID coverImg,
    long totalPlayedSeconds,
    Instant lastPlayedAt,
    long recentSeconds) {
  public RecentActivityDto toRecentActivityDto() {
    return new RecentActivityDto(
        this.applicationId,
        this.name,
        this.coverImg,
        this.totalPlayedSeconds,
        this.lastPlayedAt,
        this.recentSeconds);
  }
}
