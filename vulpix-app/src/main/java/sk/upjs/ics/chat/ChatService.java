package sk.upjs.ics.chat;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.chat.dao.ChatDao;
import sk.upjs.ics.dto.chat.ChatDto;
import sk.upjs.ics.dto.chat.MessageDto;
import sk.upjs.ics.dto.user.UserDto;

import javax.swing.plaf.basic.BasicInternalFrameTitlePane;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ChatService {
    public static final int PAGE_SIZE = 50;
    public static final int MAX_LENGTH = 1000;

    private final ChatDao chatDao;
    private final SessionStore sessionStore;

    public List<ChatDto> getChats(){
        return chatDao.getChats();
    }

    public List<MessageDto> getLatestMessages(UserDto friend) {
        return chatDao.getMessages(friend.id(), null, PAGE_SIZE);
    }

    public List<MessageDto> getOlderMessages(UserDto friend, MessageDto oldest){
        return  chatDao.getMessages(friend.id(), oldest.id(), PAGE_SIZE);
    }

    public MessageDto send(UserDto friend, String content){
        return chatDao.sendMessage(friend.id(), content);
    }
    public void markRead(UserDto friend){
        chatDao.markRead(friend.id());
    }
    public boolean isMine(MessageDto message){
        UUID me = sessionStore.requireUserProfile().id();
        return message.authorId().equals(me);
    }
    public static boolean canSend(String content){
        if (content == null) return false;
        String trimmed = content.trim();
        return !trimmed.isEmpty() && trimmed.length()<= MAX_LENGTH;
    }

}
