package sk.upjs.ics.vulpix_server.modules.chats;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.ForbiddenException;
import sk.upjs.ics.vulpix_server.modules.chats.entities.Chat;
import sk.upjs.ics.vulpix_server.modules.chats.entities.Message;
import sk.upjs.ics.vulpix_server.modules.users.UserService;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final  int MAX_PAGE_SIZE =100;
    private final ChatRepository chatRepository;
    private final UserService userService;

    // region: #Find
    public List<Chat> findChats(UUID userId){
        return this.chatRepository.findChats(userId);
    }

    public List<Message> findMessagge(UUID userId, UUID friendId, UUID beforeId, int limit){
        this.requireFriends(userId, friendId);

        int pagesize = Math.max(1, Math.min(limit, MAX_PAGE_SIZE));
        //no chat - no messages
        return this.chatRepository.findIdBetween(userId, friendId)
                .map(chatID ->
                        this.chatRepository.findMessages(chatID, beforeId, pagesize))
                .orElse(List.of());
    }

    //endregion: #Find

    //region: Modify

    public Message sendMessage(UUID userId, UUID friendId, String content){
        this.requireFriends(userId, friendId);
        this.chatRepository.createIfMissing(userId, friendId);
        UUID chatId = this.chatRepository.findIdBetween(userId, friendId).orElseThrow();
        return this.chatRepository.create(chatId, userId,content);
    }

    public void markRead(UUID userId, UUID friendId){
        this.requireFriends(userId, friendId);
        this.chatRepository.findIdBetween(userId, friendId)
                .ifPresent(chatId-> this.chatRepository.markRead(chatId, friendId));
    }

    //endregion: Modify

    private void requireFriends(UUID userid, UUID friendId){
        this.userService.findById(userid);
        if(!this.chatRepository.areFriends(userid, friendId))
            throw new ForbiddenException(ApiExceptionCodes.NOT_FRIENDS);
    }

}
