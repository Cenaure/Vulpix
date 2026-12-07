package sk.upjs.ics.library.dao;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import sk.upjs.ics.entities.ApplicationSpecificationsEntity;
import sk.upjs.ics.util.AppData;
import tools.jackson.databind.json.JsonMapper;

@Component
@Profile("!demo")
public class LocalApplicationSpecificationsDao implements ApplicationSpecificationsDao {
  private final JsonMapper mapper = JsonMapper.builder().build();
  protected final Map<UUID, ApplicationSpecificationsEntity> store = new HashMap<>();
  private final Path file;

  public LocalApplicationSpecificationsDao() throws IOException {
    file = AppData.configDir("vulpix").resolve("launch-settings.json");

    if (Files.exists(file)) {
      ApplicationSpecificationsEntity[] saved =
          mapper.readValue(Files.readString(file), ApplicationSpecificationsEntity[].class);
      for (ApplicationSpecificationsEntity spec : saved) {
        store.put(spec.applicationId(), spec);
      }
    }
  }

  @Override
  public synchronized Optional<ApplicationSpecificationsEntity> getByApplicationId(
      UUID applicationId) {
    return Optional.ofNullable(store.get(applicationId));
  }

  @Override
  public synchronized ApplicationSpecificationsEntity save(ApplicationSpecificationsEntity spec) {
    store.put(spec.applicationId(), spec);
    persist();
    return spec;
  }

  @Override
  public synchronized void delete(UUID applicationId) {
    store.remove(applicationId);
    persist();
  }

  private void persist() {
    try {
      Files.writeString(file, mapper.writeValueAsString(store.values()));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
