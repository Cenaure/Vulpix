package sk.upjs.ics.vulpix_server.modules.friendships.entities;

import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;

import java.util.UUID;

public record IncomingFriendship(
  UUID from_user,
  String username,
  UUID avatarImg,
  UUID friendshipId
) {
  public IncomingFriendshipDto toIncomingFriendshipDto() {
    return new IncomingFriendshipDto(
        this.from_user,
        this.username,
        this.avatarImg,
        this.friendshipId
    );
  }
}
