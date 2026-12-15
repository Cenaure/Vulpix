package sk.upjs.ics.vulpix_server.modules.applications;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.NotFoundException;
import sk.upjs.ics.vulpix_server.modules.applications.entities.Application;
import sk.upjs.ics.vulpix_server.modules.media.MediaService;
import sk.upjs.ics.vulpix_server.modules.users.UserService;

@Service
@RequiredArgsConstructor
public class ApplicationService {
  private final ApplicationRepository applicationRepository;
  private final UserService userService;
  private final MediaService mediaService;
  private final ApplicationImageService applicationImageService;

  public Application create(UUID userId, CreateApplicationDto dto) {
    Application created =
        this.applicationRepository.create(
            userId, dto.name(), dto.protonVersion(), dto.launchOptions());

    return this.applicationImageService.autoselect(created);
  }

  public List<Application> find(UUID userId) {
    return this.applicationRepository.findByUserId(userId);
  }

  public Application findById(UUID id, UUID requesterId) {
    return this.applicationRepository
        .findById(id)
        .filter(app -> app.userId().equals(requesterId) || !app.isPrivate())
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.APPLICATION_NOT_FOUND));
  }

  public List<Application> findVisible(UUID ownerId, UUID requesterId) {
    if (ownerId.equals(requesterId)) return this.applicationRepository.findByUserId(ownerId);

    this.userService.findById(ownerId);
    return this.applicationRepository.findPublicByUserId(ownerId);
  }

  public Application update(UUID id, UUID userId, UpdateApplicationDto dto) {
    return this.applicationRepository
        .update(id, userId, dto.name(), dto.protonVersion(), dto.launchOptions(), dto.isPrivate())
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.APPLICATION_NOT_FOUND));
  }

  public Application findOwned(UUID id, UUID userId) {
    return this.applicationRepository
        .findById(id)
        .filter(app -> app.userId().equals(userId))
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.APPLICATION_NOT_FOUND));
  }

  public void delete(UUID id, UUID userId) {
    Application app = this.findOwned(id, userId);

    boolean deleted = this.applicationRepository.delete(id, userId);
    if (!deleted) throw new NotFoundException(ApiExceptionCodes.APPLICATION_NOT_FOUND);

    Stream.of(app.coverImg(), app.backgroundImg(), app.iconImg())
        .forEach(this.mediaService::deleteIfExists);
  }
}
