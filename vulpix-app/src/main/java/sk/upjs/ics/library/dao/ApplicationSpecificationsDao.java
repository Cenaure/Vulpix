package sk.upjs.ics.library.dao;

import java.util.Optional;
import java.util.UUID;
import sk.upjs.ics.launcher.ApplicationSpecifications;

public interface ApplicationSpecificationsDao {
  Optional<ApplicationSpecifications> getByApplicationId(UUID applicationId);

  ApplicationSpecifications save(ApplicationSpecifications specifications);

  void delete(UUID applicationId);
}
