package sk.upjs.ics.dto.application;

import java.time.Instant;
import java.util.UUID;

public record ApplicationDto(
    UUID id,
    //    UUID user_id,
    String name,
    Long playedSeconds,
    UUID backgroundImage,
    UUID logoImg,
    UUID iconImg,
    UUID coverImg,
    Boolean isPrivate,
    String protonVersion,
    String launchOptions,
    Instant addedAt) {}
