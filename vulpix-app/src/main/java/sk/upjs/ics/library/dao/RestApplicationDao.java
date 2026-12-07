package sk.upjs.ics.library.dao;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;
import sk.upjs.ics.util.http.Http;

@Component
@RequiredArgsConstructor
public class RestApplicationDao implements ApplicationDao {
  private final Http http;

  @Override
  public ApplicationDto create(CreateApplicationDto dto) {
    return http.post("/applications", dto, ApplicationDto.class);
  }

  @Override
  public List<ApplicationDto> get() {
    return Arrays.asList(http.get("/applications", ApplicationDto[].class));
  }

  @Override
  public ApplicationDto getById(UUID id) {
    return http.get("/applications/" + id, ApplicationDto.class);
  }

  @Override
  public ApplicationDto update(UUID id, UpdateApplicationDto dto) {
    return http.put("/applications/" + id, dto, ApplicationDto.class);
  }

  @Override
  public void delete(UUID id) {
    http.delete("/applications/" + id);
  }

  @Override
  public ApplicationDto autoselectImages(UUID id, Long steamGridDbGameId) {
    String path = "/applications/" + id + "/images/autoselect";
    if (steamGridDbGameId != null) path += "?steamGridDbGameId=" + steamGridDbGameId;
    return http.post(path, ApplicationDto.class);
  }

  @Override
  public List<ApplicationDto> getByUser(UUID ownerId) {
    return Arrays.asList(http.get("/applications/users/" + ownerId, ApplicationDto[].class));
  }
}
