package sk.upjs.ics.util;

import java.time.ZoneOffset;
import java.util.UUID;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.entities.ApplicationEntity;

public class DtoToEntity {
  public static ApplicationEntity toEntity(ApplicationDto dto, UUID userId) {
    return new ApplicationEntity(
        dto.id(),
        userId,
        dto.name(),
        dto.playedSeconds() == null ? 0 : dto.playedSeconds(),
        dto.backgroundImage(),
        dto.logoImg(),
        dto.iconImg(),
        dto.coverImg(),
        Boolean.TRUE.equals(dto.isPrivate()),
        dto.addedAt() == null ? null : dto.addedAt().atOffset(ZoneOffset.UTC));
  }
}
