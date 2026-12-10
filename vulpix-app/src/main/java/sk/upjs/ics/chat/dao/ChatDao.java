package sk.upjs.ics.chat.dao;

import java.util.List;
import java.util.UUID;
import sk.upjs.ics.dto.chat.ChatDto;
import sk.upjs.ics.dto.chat.MessageDto;

public interface ChatDao {
  List<ChatDto> getChats();

  List<MessageDto> getMessages(UUID friendId, UUID beforeId, int limit);

  MessageDto sendMessage(UUID friendId, String content);

  void markRead(UUID friendID);
}
