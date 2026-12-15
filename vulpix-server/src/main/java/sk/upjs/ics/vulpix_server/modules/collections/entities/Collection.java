package sk.upjs.ics.vulpix_server.modules.collections.entities;

import java.util.List;
import java.util.UUID;
import sk.upjs.ics.dto.collection.CollectionDto;
import sk.upjs.ics.dto.collection.CollectionWithApplicationsDto;
import sk.upjs.ics.vulpix_server.modules.applications.entities.Application;

public record Collection(UUID id, UUID userId, String name) {
  public CollectionDto toCollectionDto() {
    return new CollectionDto(this.id(), this.userId(), this.name());
  }

  public CollectionWithApplicationsDto toCollectionDto(List<Application> applications) {
    return new CollectionWithApplicationsDto(
        this.id(),
        this.userId(),
        this.name(),
        applications.stream().map(Application::toApplicationDto).toList());
  }
}
