package sk.upjs.ics.friends.dao;

import java.util.List;
import java.util.UUID;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;
import sk.upjs.ics.dto.user.UserDto;

public interface FriendshipDao {
  List<UserDto> getFriends();

  List<IncomingFriendshipDto> getIncomingRequests();

  void sendRequest(UUID toUserId);

  void acceptRequest(UUID friendshipId);

  void declineRequest(UUID friendshipID);

  void removeFriend(UUID friendID);
}
