package sk.upjs.ics.dto.collection;

import java.util.List;
import java.util.UUID;
import sk.upjs.ics.dto.application.ApplicationDto;

public record CollectionWithApplicationsDto(
    UUID id, UUID userId, String name, List<ApplicationDto> applications) {}
