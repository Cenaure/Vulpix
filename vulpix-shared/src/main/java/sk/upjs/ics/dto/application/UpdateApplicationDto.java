package sk.upjs.ics.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateApplicationDto(
    @NotBlank @Size(max = 200) String name,
    @Size(max = 200) String protonVersion,
    @Size(max = 200) String launchOptions,
    @NotNull Boolean isPrivate) {}
