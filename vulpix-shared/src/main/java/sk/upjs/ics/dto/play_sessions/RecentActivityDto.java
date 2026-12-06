package sk.upjs.ics.dto.play_sessions;

import java.time.Instant;
import java.util.UUID;

public record RecentActivityDto(
    UUID applicationId,
    String name,
    UUID coverImg,
    Long totalPlayedSeconds,
    Instant lastPlayedAt,
    Long recentSeconds) {}
