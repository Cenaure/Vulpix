package sk.upjs.ics.dto.play_sessions;

import java.time.Instant;
import java.util.UUID;

public record PlaySessionDto(UUID id, UUID applicationId, Instant startedAt, Instant finishedAt) {}
