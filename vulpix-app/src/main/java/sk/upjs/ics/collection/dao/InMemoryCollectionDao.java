package sk.upjs.ics.collection.dao;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.collection.CollectionDto;
import sk.upjs.ics.entities.ApplicationEntity;
import sk.upjs.ics.entities.CollectionEntity;
import sk.upjs.ics.library.service.ApplicationService;

@Component
@Profile("demo")
public class InMemoryCollectionDao implements CollectionDao {
  private final ApplicationService applicationService;

  private final Map<UUID, CollectionDto> collections = new LinkedHashMap<>();
  private final Map<UUID, Set<UUID>> links = new HashMap<>();
  private final Set<UUID> seededUsers = new HashSet<>();

  public InMemoryCollectionDao(ApplicationService applicationService) {
    this.applicationService = applicationService;
  }

  @Override
  public synchronized List<CollectionDto> getAllByUser(UUID userId) {
    seedIfNeeded(userId);
    return collections.values().stream()
        .filter(c -> c.userId().equals(userId))
        .sorted(Comparator.comparing(CollectionDto::name, String.CASE_INSENSITIVE_ORDER))
        .toList();
  }

  @Override
  public synchronized Optional<CollectionDto> getById(UUID id) {
    return Optional.ofNullable(collections.get(id));
  }

  @Override
  public synchronized CollectionDto save(CollectionDto collection) {
    UUID id = collection.id() != null ? collection.id() : UUID.randomUUID();
    CollectionDto saved = new CollectionDto(id, collection.userId(), collection.name());
    collections.put(id, saved);
    links.putIfAbsent(id, new LinkedHashSet<>());
    return saved;
  }

  @Override
  public synchronized void delete(UUID id) {
    collections.remove(id);
    links.remove(id);
  }

  @Override
  public synchronized List<ApplicationDto> getApplications(UUID collectionId) {
    return links.getOrDefault(collectionId, Set.of()).stream()
        .map(applicationService::getById)
        .flatMap(Optional::stream)
        .sorted(Comparator.comparing(ApplicationDto::name, String.CASE_INSENSITIVE_ORDER))
        .toList();
  }

  @Override
  public synchronized void addApplication(UUID collectionId, UUID applicationId) {
    if (collections.containsKey(collectionId)) {
      links.computeIfAbsent(collectionId, k -> new LinkedHashSet<>()).add(applicationId);
    }
  }

  @Override
  public synchronized void removeApplication(UUID collectionId, UUID applicationId) {
    Set<UUID> apps = links.get(collectionId);
    if (apps != null) {
      apps.remove(applicationId);
    }
  }

  private void seedIfNeeded(UUID userId) {
    if (!seededUsers.add(userId)) {
      return;
    }
    List<ApplicationDto> apps = applicationService.getAllByUser(userId);

    CollectionDto favorites = save(new CollectionDto(null, userId, "Favorites"));
    CollectionDto backlog = save(new CollectionDto(null, userId, "Backlog"));

    for (String name : List.of("Hollow Knight", "Celeste", "Stardew Valley")) {
      addByName(apps, favorites, name);
    }
    for (String name : List.of("Dave the Diver", "Portal 2")) {
      addByName(apps, backlog, name);
    }
  }

  private void addByName(List<ApplicationDto> apps, CollectionDto collection, String name) {
    apps.stream()
        .filter(a -> a.name().equals(name))
        .findFirst()
        .ifPresent(a -> addApplication(collection.id(), a.id()));
  }
}
