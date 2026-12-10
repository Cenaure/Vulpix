package sk.upjs.ics.vulpix_server.modules.chats;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import sk.upjs.ics.dto.chat.ChatDto;
import sk.upjs.ics.dto.chat.CreateMessageDto;
import sk.upjs.ics.dto.chat.MessageDto;
import sk.upjs.ics.vulpix_server.modules.auth.AuthService;
import sk.upjs.ics.vulpix_server.modules.chats.entities.Chat;
import sk.upjs.ics.vulpix_server.modules.chats.entities.Message;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@RestController
@RequestMapping("/chats")
@RequiredArgsConstructor
public class ChatController {
  private final ChatService chatService;
  private final AuthService authService;

  @GetMapping
  public List<ChatDto> getChats(@AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);
    return this.chatService.findChats(user.id()).stream().map(Chat::toChatDto).toList();
  }

  @GetMapping("/{friendId}/messages")
  public List<MessageDto> getMessages(
      @PathVariable UUID friendId,
      @RequestParam(required = false) UUID before,
      @RequestParam(defaultValue = "50") int limit,
      @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = authService.getMe(userId);
    return this.chatService.findMessagge(user.id(), friendId, before, limit).stream()
        .map(Message::toMessageDto)
        .toList();
  }

  @PostMapping("/{friendId}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  public MessageDto sendMessage(
      @PathVariable UUID friendId,
      @Valid @RequestBody CreateMessageDto dto,
      @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.chatService.sendMessage(user.id(), friendId, dto.content()).toMessageDto();
  }

  @PostMapping("/{friendId}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void markRead(@PathVariable UUID friendId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);
    this.chatService.markRead(user.id(), friendId);
  }
}
