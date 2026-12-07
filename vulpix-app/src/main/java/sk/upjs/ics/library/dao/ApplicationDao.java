package sk.upjs.ics.library.dao;

import java.util.List;
import java.util.UUID;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;

public interface ApplicationDao {
  ApplicationDto create(CreateApplicationDto dto);

  List<ApplicationDto> get();

  ApplicationDto getById(UUID id);

  ApplicationDto update(UUID id, UpdateApplicationDto dto);

  void delete(UUID id);

  //  ApplicationDto uploadImage(UUID id, String kind, )

  ApplicationDto autoselectImages(UUID id, Long steamGridDbGameId);

  List<ApplicationDto> getByUser(UUID ownerId);
}
