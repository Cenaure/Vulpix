package sk.upjs.ics.vulpix_server.modules.friendships.entities;

import java.util.UUID;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;

public record IncomingFriendship(
    UUID from_user, String username, UUID avatarImg, UUID friendshipId) {
  public IncomingFriendshipDto toIncomingFriendshipDto() {
    return new IncomingFriendshipDto(
        this.from_user, this.username, this.avatarImg, this.friendshipId);
  }
}
