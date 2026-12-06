package sk.upjs.ics.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateApplicationDto(
    @NotBlank @Size(max = 200) String name,
    @Size(max = 200) String protonVersion, // optional native Linux / Windows have none,
    @Size(max = 200) String launchOptions) // optional
{}
