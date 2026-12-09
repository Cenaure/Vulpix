package sk.upjs.ics.library.dao;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import sk.upjs.ics.launcher.ApplicationSpecifications;

@Component
@Profile("demo")
public class InMemoryApplicationSpecificationsDao implements ApplicationSpecificationsDao {
  private final Map<UUID, ApplicationSpecifications> store = new HashMap<>();

  @Override
  public synchronized Optional<ApplicationSpecifications> getByApplicationId(UUID applicationId) {
    return Optional.ofNullable(store.get(applicationId));
  }

  @Override
  public synchronized ApplicationSpecifications save(ApplicationSpecifications spec) {
    store.put(spec.applicationId(), spec);
    return spec;
  }

  @Override
  public synchronized void delete(UUID applicationId) {
    store.remove(applicationId);
  }
}
