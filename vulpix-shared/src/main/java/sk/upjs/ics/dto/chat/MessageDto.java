package sk.upjs.ics.dto.chat;

import java.time.Instant;
import java.util.UUID;

public record MessageDto(UUID id, UUID chatId, UUID authorId, String content, Instant sentAt) {}
