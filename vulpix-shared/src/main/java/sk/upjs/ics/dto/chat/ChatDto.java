package sk.upjs.ics.dto.chat;

import java.time.Instant;
import java.util.UUID;

public record ChatDto(
    UUID id,
    UUID friendId,
    String username,
    UUID avatarImg,
    Long unreadMessages,
    Instant lastMessageAt) {}
