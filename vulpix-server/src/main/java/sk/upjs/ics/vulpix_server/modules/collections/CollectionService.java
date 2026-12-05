package sk.upjs.ics.vulpix_server.modules.collections;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.upjs.ics.dto.collection.AddToCollectionDto;
import sk.upjs.ics.dto.collection.CreateCollectionDto;
import sk.upjs.ics.dto.collection.RemoveFromCollectionDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.NotFoundException;
import sk.upjs.ics.vulpix_server.modules.applications.ApplicationService;
import sk.upjs.ics.vulpix_server.modules.applications.entities.Application;
import sk.upjs.ics.vulpix_server.modules.collections.entities.Collection;

@Service
@RequiredArgsConstructor
public class CollectionService {
  private final CollectionRepository collectionRepository;
  private final ApplicationService applicationService;

  public Collection create(UUID userId, CreateCollectionDto dto) {
    return this.collectionRepository.create(userId, dto.name());
  }

  public List<Collection> find(UUID userId) {
    return this.collectionRepository.findByUserId(userId);
  }

  public Collection findOwned(UUID id, UUID userId) {
    return this.collectionRepository
        .findById(id)
        .filter(collection -> collection.userId().equals(userId))
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.COLLECTION_NOT_FOUND));
  }

  public List<Application> findApplications(UUID collectionId, UUID userId) {
    return this.collectionRepository.findApplications(collectionId, userId);
  }

  // Own applications and public applications of other users can be added
  @Transactional
  public Collection addApplications(UUID id, UUID userId, AddToCollectionDto dto) {
    Collection collection = this.findOwned(id, userId);

    for (UUID applicationId : dto.applications()) {
      this.applicationService.findById(applicationId, userId);
      this.collectionRepository.addApplication(collection.id(), applicationId);
    }

    return collection;
  }

  @Transactional
  public Collection removeApplications(UUID id, UUID userId, RemoveFromCollectionDto dto) {
    Collection collection = this.findOwned(id, userId);

    for (UUID applicationId : dto.applications()) {
      this.collectionRepository.removeApplication(collection.id(), applicationId);
    }

    return collection;
  }

  public void delete(UUID id, UUID userId) {
    boolean deleted = this.collectionRepository.delete(id, userId);
    if (!deleted) throw new NotFoundException(ApiExceptionCodes.COLLECTION_NOT_FOUND);
  }
}
