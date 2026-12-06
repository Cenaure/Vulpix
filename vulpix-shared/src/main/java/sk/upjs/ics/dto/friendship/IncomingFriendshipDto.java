package sk.upjs.ics.dto.friendship;

import java.util.UUID;

public record IncomingFriendshipDto(
    UUID from_user,
    String username,
    UUID avatarImg,
    UUID friendshipId
) {}
