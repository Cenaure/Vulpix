package sk.upjs.ics.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateApplicationDto(
    @NotBlank @Size(max = 200) String name,
    @NotBlank @Size(max = 200) String protonVersion,
    @NotBlank @Size(max = 200) String launchOptions) {}
