package sk.upjs.ics.chat.dao;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.chat.ChatDto;
import sk.upjs.ics.dto.chat.CreateMessageDto;
import sk.upjs.ics.dto.chat.MessageDto;
import sk.upjs.ics.util.http.Http;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RestChatDao implements ChatDao {
    private final Http http;
    @Override
    public List<ChatDto> getChats() {
        return list(http.get("/chats",ChatDto[].class));
    }

    @Override
    public List<MessageDto> getMessages(UUID friendId, UUID beforeId, int limit) {
        String query = "?limits" + limit + ((beforeId == null)?"":"&before="+beforeId);
        return list(http.get("/chats/"+friendId+"/messages"+query, MessageDto[].class));
    }

    @Override
    public MessageDto sendMessage(UUID friendId, String content) {
        return http.post("/chats/"+friendId+"/messages", new CreateMessageDto(content), MessageDto.class);
    }

    @Override
    public void markRead(UUID friendID) {
        http.post("/chats/"+friendID+"/read");
    }
    private static <T> List<T> list(T[] array) {
        return array == null ? List.of() : Arrays.asList(array);
    }
}
