package sk.upjs.ics.collection.dao;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.application.ApplicationDto;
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
  public List<CollectionDto> getAllByUser(UUID userId) {
    CollectionDto[] collections = http.get("/collections", CollectionDto[].class);
    return Arrays.stream(collections).toList();
  }

  @Override
  public Optional<CollectionDto> getById(UUID id) {
    try {
      CollectionWithApplicationsDto dto =
          http.get("/collections/" + id, CollectionWithApplicationsDto.class);
      return Optional.of(new CollectionDto(dto.id(), dto.userId(), dto.name()));
    } catch (ApiException e) {
      if (e.getStatus() == 404) return Optional.empty();
      throw e;
    }
  }

  @Override
  public CollectionDto save(CollectionDto collection) {
    if (collection.id() != null) {
      throw new UnsupportedOperationException("renaming collections is not supported yet");
    }
    CollectionDto created =
        http.post("/collections", new CreateCollectionDto(collection.name()), CollectionDto.class);

    return created;
  }

  @Override
  public void delete(UUID id) {
    http.delete("/collections/" + id);
  }

  @Override
  public List<ApplicationDto> getApplications(UUID collectionId) {
    CollectionWithApplicationsDto dto =
        http.get("/collections/" + collectionId, CollectionWithApplicationsDto.class);
    return dto.applications();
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
}
