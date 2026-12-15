package sk.upjs.ics.launcher;

import java.util.UUID;

public record ApplicationSpecifications(
    UUID applicationId,
    String applicationPath,
    String protonVersion,
    String winePrefix,
    String launchOptions) {}
