package sk.upjs.ics.vulpix_server.modules.applications.entities;

import java.time.Instant;
import java.util.UUID;
import sk.upjs.ics.dto.application.ApplicationDto;

public record Application(
    UUID id,
    UUID userId,
    String name,
    Long playedSeconds,
    UUID backgroundImg,
    UUID iconImg,
    UUID coverImg,
    Boolean isPrivate,
    String protonVersion,
    String launchOptions,
    Instant addedAt) {
  public ApplicationDto toApplicationDto() {
    return new ApplicationDto(
        this.id(),
        this.userId(),
        this.name(),
        this.playedSeconds(),
        this.backgroundImg(),
        this.iconImg(),
        this.coverImg(),
        this.isPrivate(),
        this.protonVersion(),
        this.launchOptions(),
        this.addedAt());
  }
}
