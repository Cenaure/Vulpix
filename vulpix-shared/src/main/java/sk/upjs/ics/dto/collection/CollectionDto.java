package sk.upjs.ics.dto.collection;

import java.util.UUID;

public record CollectionDto(
    UUID id,
    UUID userId,
    String name
) {}
