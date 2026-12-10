package sk.upjs.ics.chat.dao;

import sk.upjs.ics.dto.chat.ChatDto;
import sk.upjs.ics.dto.chat.MessageDto;

import java.util.List;
import java.util.UUID;

public interface ChatDao {
    List<ChatDto> getChats();
    List<MessageDto> getMessages(UUID friendId, UUID beforeId, int limit);
    MessageDto sendMessage(UUID friendId, String content);
     void markRead(UUID friendID);
}
