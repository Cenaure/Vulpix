package sk.upjs.ics.vulpix_server.modules.chats.entities;

import sk.upjs.ics.dto.chat.ChatDto;

import java.time.Instant;
import java.util.UUID;

public record Chat(
        UUID id,
        UUID friendId,
        String username,
        UUID avatarImg,
        long unreadMessages,
        Instant lastMessageAt
) {
    public ChatDto toChatDto() {
        return new ChatDto(
                this.id,
                this.friendId,
                this.username,
                this.avatarImg,
                this.unreadMessages,
                this.lastMessageAt
        );
    }
}
