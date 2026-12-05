package sk.upjs.ics.dto.collection;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record RemoveFromCollectionDto(
    @NotEmpty List<UUID> applications
) { }
