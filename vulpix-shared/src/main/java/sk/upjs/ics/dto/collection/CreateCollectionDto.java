package sk.upjs.ics.dto.collection;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCollectionDto(
    @NotBlank @Size(max = 100) String name
) {}
