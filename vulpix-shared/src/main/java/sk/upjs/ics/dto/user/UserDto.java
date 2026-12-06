package sk.upjs.ics.dto.user;

import java.time.Instant;
import java.util.UUID;

public record UserDto(
    UUID id,
    String username,
    UUID avatarImg,
    Instant lastSeenAt
) { }
