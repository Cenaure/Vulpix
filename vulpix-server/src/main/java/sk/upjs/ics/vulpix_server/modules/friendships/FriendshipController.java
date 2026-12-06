package sk.upjs.ics.vulpix_server.modules.friendships;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.vulpix_server.modules.auth.AuthService;
import sk.upjs.ics.vulpix_server.modules.friendships.entities.IncomingFriendship;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@RestController
@RequestMapping("/friendships")
@RequiredArgsConstructor
public class FriendshipController {
  private final FriendshipService friendshipService;
  private final AuthService authService;

  @GetMapping
  public List<UserDto> getFriends(@AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.friendshipService.findFriends(user.id()).stream()
        .map(User::toUserDto)
        .toList();
  }

  @DeleteMapping("/{friendId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void removeFriend(@PathVariable UUID friendId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    this.friendshipService.removeFriend(user.id(), friendId);
  }

  @GetMapping("/requests/incoming")
  public List<IncomingFriendshipDto> getIncoming(@AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.friendshipService.findIncoming(user.id()).stream()
        .map(IncomingFriendship::toIncomingFriendshipDto)
        .toList();
  }

  @PostMapping("/requests/{toUserId}")
  @ResponseStatus(HttpStatus.CREATED)
  public void sendRequest(@PathVariable UUID toUserId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    this.friendshipService.sendRequest(user.id(), toUserId);
  }

  @PostMapping("/requests/{friendshipId}/accept")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void acceptRequest(@PathVariable UUID friendshipId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    this.friendshipService.acceptRequest(user.id(), friendshipId);
  }

  @DeleteMapping("/requests/{friendshipId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void declineRequest(@PathVariable UUID friendshipId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    this.friendshipService.declineRequest(user.id(), friendshipId);
  }
}
