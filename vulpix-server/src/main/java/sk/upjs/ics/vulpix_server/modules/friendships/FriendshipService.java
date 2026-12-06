package sk.upjs.ics.vulpix_server.modules.friendships;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.BadRequestException;
import sk.upjs.ics.vulpix_server.common.exceptions.ConflictException;
import sk.upjs.ics.vulpix_server.common.exceptions.NotFoundException;
import sk.upjs.ics.vulpix_server.modules.friendships.entities.IncomingFriendship;
import sk.upjs.ics.vulpix_server.modules.users.UserService;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@Service
@RequiredArgsConstructor
public class FriendshipService {
  private final FriendshipRepository friendshipRepository;
  private final UserService userService;

  // region: # Find

  public List<User> findFriends(UUID userId) {
    return this.friendshipRepository.findFriends(userId);
  }

  public List<IncomingFriendship> findIncoming(UUID userId) {
    return this.friendshipRepository.findIncoming(userId);
  }

  // endregion: # Find

  // region: # Modify

  public void sendRequest(UUID fromId, UUID toId) {
    if (fromId.equals(toId))
      throw new BadRequestException(ApiExceptionCodes.CANNOT_FRIEND_YOURSELF);

    // throws USER_NOT_FOUND for missing or deactivated users
    this.userService.findById(toId);

    boolean exists = this.friendshipRepository.existsBetween(fromId, toId);
    if (exists) throw new ConflictException(ApiExceptionCodes.FRIENDSHIP_ALREADY_EXISTS);

    this.friendshipRepository.sendRequest(fromId, toId);
  }

  public void acceptRequest(UUID userId, UUID friendshipId) {
    boolean accepted = this.friendshipRepository.acceptRequest(userId, friendshipId);
    if (!accepted) throw new NotFoundException(ApiExceptionCodes.FRIEND_REQUEST_NOT_FOUND);
  }

  public void declineRequest(UUID userId, UUID friendshipId) {
    boolean declined = this.friendshipRepository.declineRequest(userId, friendshipId);
    if (!declined) throw new NotFoundException(ApiExceptionCodes.FRIEND_REQUEST_NOT_FOUND);
  }

  public void removeFriend(UUID userId, UUID friendId) {
    boolean removed = this.friendshipRepository.removeFriend(userId, friendId);
    if (!removed) throw new NotFoundException(ApiExceptionCodes.FRIENDSHIP_NOT_FOUND);
  }

  // endregion: # Modify
}
