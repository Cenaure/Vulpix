package sk.upjs.ics.library.dao;

import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;
import sk.upjs.ics.entities.ApplicationEntity;
import sk.upjs.ics.util.http.ApiException;
import sk.upjs.ics.util.http.Http;

@Component
@Profile("!demo")
@RequiredArgsConstructor
public class RestApplicationDao implements ApplicationDao {
  private final Http http;
  private final SessionStore sessionStore;

  @Override
  public List<ApplicationEntity> getAllByUser(UUID userId) {
    String path = isMe(userId) ? "/applications" : "/applications/users/" + userId;
    ApplicationDto[] apps = http.get(path, ApplicationDto[].class);
    return Arrays.stream(apps).map(dto -> toEntity(dto, userId)).toList();
  }

  @Override
  public Optional<ApplicationEntity> getById(UUID id) {
    try {
      return Optional.of(toEntity(http.get("/applications/" + id, ApplicationDto.class), myId()));
    } catch (ApiException e) {
      if (e.getStatus() == 404) return Optional.empty();
      throw e;
    }
  }

  @Override
  public ApplicationEntity save(ApplicationEntity application) {
    ApplicationDto saved;
    if (application.id() == null) {
      saved =
          http.post(
              "/applications",
              new CreateApplicationDto(application.name(), null, null),
              ApplicationDto.class);
      if (application.isPrivate()) saved = update(saved.id(), application);
    } else {
      saved = update(application.id(), application);
    }
    return toEntity(saved, myId());
  }

  @Override
  public void delete(UUID id) {
    http.delete("/applications/" + id);
  }

  private ApplicationDto update(UUID id, ApplicationEntity app) {
    return http.put(
        "/applications/" + id,
        new UpdateApplicationDto(app.name(), null, null, app.isPrivate()),
        ApplicationDto.class);
  }

  private boolean isMe(UUID userId) {
    return userId.equals(myId());
  }

  private UUID myId() {
    return sessionStore.requireUserProfile().id();
  }

  private static ApplicationEntity toEntity(ApplicationDto dto, UUID userId) {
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
