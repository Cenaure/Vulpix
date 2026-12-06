package sk.upjs.ics.vulpix_server.modules.users.entities;

import java.time.Instant;
import java.util.UUID;
import sk.upjs.ics.dto.auth.UserProfileDto;

public record User(
    UUID id,
    String username,
    String email,
    String passwordHash,
    UUID avatarImg,
    Instant createdAt,
    Instant deactivatedAt,
    Instant lastLoginAt,
    Instant lastSeenAt) {
  public UserProfileDto toUserProfileDto() {
    return new UserProfileDto(
        this.id(),
        this.username(),
        this.email(),
        this.avatarImg(),
        this.createdAt(),
        this.lastLoginAt());
  }
}
