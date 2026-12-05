package sk.upjs.ics.dto.collection;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record AddToCollectionDto(
    @NotEmpty List<UUID> applications
) { }
