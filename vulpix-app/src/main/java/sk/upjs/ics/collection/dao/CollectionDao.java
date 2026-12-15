package sk.upjs.ics.collection.dao;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.collection.CollectionDto;

public interface CollectionDao {
  List<CollectionDto> getAllByUser(UUID userId);

  Optional<CollectionDto> getById(UUID id);

  CollectionDto save(CollectionDto collection);

  void delete(UUID id);

  List<ApplicationDto> getApplications(UUID collectionId);

  void addApplication(UUID collectionId, UUID applicationId);

  void removeApplication(UUID collectionId, UUID applicationId);
}
