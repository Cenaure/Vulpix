package sk.upjs.ics.vulpix_server.modules.chats.entities;

import java.time.Instant;
import java.util.UUID;
import sk.upjs.ics.dto.chat.MessageDto;

public record Message(UUID id, UUID chatId, UUID authorId, String content, Instant sentAt) {
  public MessageDto toMessageDto() {
    return new MessageDto(this.id, this.chatId, this.authorId, this.content, this.sentAt);
  }
}
