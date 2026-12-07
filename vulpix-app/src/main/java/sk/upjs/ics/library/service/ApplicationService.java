package sk.upjs.ics.library.service;

import static sk.upjs.ics.util.DtoToEntity.toEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;
import sk.upjs.ics.library.dao.ApplicationDao;
import sk.upjs.ics.util.http.ApiException;

@Component
@RequiredArgsConstructor
public class ApplicationService {
  private final ApplicationDao applicationDao;
  private final SessionStore sessionStore;

  public ApplicationDto create(CreateApplicationDto dto) {
    return this.applicationDao.create(dto);
  }

  public List<ApplicationDto> getAllByUser(UUID userId) {
    return isMe(userId) ? this.applicationDao.get() : this.applicationDao.getByUser(userId);
  }

  public Optional<ApplicationDto> getById(UUID id) {
    try {
      return Optional.of(this.applicationDao.getById(id));
    } catch (ApiException e) {
      if (e.getStatus() == 404) return Optional.empty();
      throw e;
    }
  }

  public ApplicationDto update(UUID id, UpdateApplicationDto dto) {
    return this.applicationDao.update(id, dto);
  }

  public void delete(UUID id) {
    this.applicationDao.delete(id);
  }

  public ApplicationDto autoselectImages(UUID id, Long steamGridDbGameId) {
    return this.applicationDao.autoselectImages(id, steamGridDbGameId);
  }

  private boolean isMe(UUID userId) {
    return userId.equals(myId());
  }

  private UUID myId() {
    return this.sessionStore.requireUserProfile().id();
  }
}
