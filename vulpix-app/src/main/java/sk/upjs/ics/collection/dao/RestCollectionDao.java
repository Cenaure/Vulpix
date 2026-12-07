package sk.upjs.ics.collection.dao;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.collection.*;
import sk.upjs.ics.entities.ApplicationEntity;
import sk.upjs.ics.entities.CollectionEntity;
import sk.upjs.ics.util.DtoToEntity;
import sk.upjs.ics.util.http.ApiException;
import sk.upjs.ics.util.http.Http;

@Component
@RequiredArgsConstructor
@Profile("!demo")
public class RestCollectionDao implements CollectionDao {
  private final Http http;

  @Override
  public List<CollectionEntity> getAllByUser(UUID userId) {
    CollectionDto[] collections = http.get("/collections", CollectionDto[].class);
    return Arrays.stream(collections).map(RestCollectionDao::toEntity).toList();
  }

  @Override
  public Optional<CollectionEntity> getById(UUID id) {
    try {
      CollectionWithApplicationsDto dto =
          http.get("/collections/" + id, CollectionWithApplicationsDto.class);
      return Optional.of(new CollectionEntity(dto.id(), dto.userId(), dto.name()));
    } catch (ApiException e) {
      if (e.getStatus() == 404) return Optional.empty();
      throw e;
    }
  }

  @Override
  public CollectionEntity save(CollectionEntity collection) {
    if (collection.id() != null) {
      throw new UnsupportedOperationException("renaming collections is not supported yet");
    }
    CollectionDto created =
        http.post("/collections", new CreateCollectionDto(collection.name()), CollectionDto.class);

    return toEntity(created);
  }

  @Override
  public void delete(UUID id) {
    http.delete("/collections/" + id);
  }

  @Override
  public List<ApplicationEntity> getApplications(UUID collectionId) {
    CollectionWithApplicationsDto dto =
        http.get("/collections/" + collectionId, CollectionWithApplicationsDto.class);
    return dto.applications().stream().map(app -> DtoToEntity.toEntity(app, dto.userId())).toList();
  }

  @Override
  public void addApplication(UUID collectionId, UUID applicationId) {
    http.post(
        "/collections/" + collectionId + "/applications",
        new AddToCollectionDto(List.of(applicationId)),
        CollectionWithApplicationsDto.class);
  }

  @Override
  public void removeApplication(UUID collectionId, UUID applicationId) {
    http.delete(
        "/collections/" + collectionId + "/applications",
        new RemoveFromCollectionDto(List.of(applicationId)),
        CollectionWithApplicationsDto.class);
  }

  private static CollectionEntity toEntity(CollectionDto dto) {
    return new CollectionEntity(dto.id(), dto.userId(), dto.name());
  }
}
