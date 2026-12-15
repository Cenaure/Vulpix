package sk.upjs.ics.friends.dao;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.util.http.Http;

@Component
@RequiredArgsConstructor
public class RestFriendshipDao implements FriendshipDao {

  private final Http http;

  @Override
  public List<UserDto> getFriends() {
    return list(http.get("/friendships", UserDto[].class));
  }

  @Override
  public List<IncomingFriendshipDto> getIncomingRequests() {
    return list(http.get("/friendships/requests/incoming", IncomingFriendshipDto[].class));
  }

  @Override
  public void sendRequest(UUID toUserId) {
    http.post("/friendships/requests/" + toUserId);
  }

  @Override
  public void acceptRequest(UUID friendshipId) {
    http.post("/friendships/requests/" + friendshipId + "/accept");
  }

  @Override
  public void declineRequest(UUID friendshipId) {
    http.delete("/friendships/requests/" + friendshipId);
  }

  @Override
  public void removeFriend(UUID friendID) {
    http.delete("/friendships/" + friendID);
  }

  private static <T> List<T> list(T[] array) {
    return array == null ? List.of() : Arrays.asList(array);
  }
}
