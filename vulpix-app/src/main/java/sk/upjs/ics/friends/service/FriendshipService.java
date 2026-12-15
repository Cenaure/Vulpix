package sk.upjs.ics.friends.service;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.friends.dao.FriendshipDao;
import sk.upjs.ics.profile.dao.UserDao;
import sk.upjs.ics.util.http.ApiException;

@Component
@RequiredArgsConstructor
public class FriendshipService {

  private final FriendshipDao friendshipDao;
  private final UserDao userDao;
  private final SessionStore sessionStore;

  public List<UserDto> getFriends() {
    return friendshipDao.getFriends();
  }

  public List<IncomingFriendshipDto> getIncomingFrienRequests() {
    return friendshipDao.getIncomingRequests();
  }

  public UserDto sendRequest(String username) {
    UserDto user =
        userDao
            .search(username.trim())
            .orElseThrow(() -> new ApiException(404, ApiExceptionCodes.USER_NOT_FOUND));

    UUID me = sessionStore.requireUserProfile().id();
    if (user.id().equals(me)) {
      throw new ApiException(400, ApiExceptionCodes.CANNOT_FRIEND_YOURSELF);
    }

    friendshipDao.sendRequest(user.id());
    return user;
  }

  public void accept(IncomingFriendshipDto request) {
    friendshipDao.acceptRequest(request.friendshipId());
  }

  public void decline(IncomingFriendshipDto request) {
    friendshipDao.declineRequest(request.friendshipId());
  }

  public void remove(UserDto friend) {
    friendshipDao.removeFriend(friend.id());
  }

  public static boolean matches(UserDto friend, String query) {
    if (query == null || query.isBlank()) return true;
    return friend.username().toLowerCase().contains(query.trim().toLowerCase());
  }
}
