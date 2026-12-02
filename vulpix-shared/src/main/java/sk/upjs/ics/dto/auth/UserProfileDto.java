package sk.upjs.ics.dto.auth;

import java.time.Instant;
import java.util.UUID;

public record UserProfileDto(
    UUID id,
    String username,
    String email,
    UUID avatarImg,
    Instant createdAt,
    Instant lastLoginAt) {}
