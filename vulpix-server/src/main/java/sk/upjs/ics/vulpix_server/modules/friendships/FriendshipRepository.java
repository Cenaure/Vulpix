package sk.upjs.ics.vulpix_server.modules.friendships;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sk.upjs.ics.vulpix_server.modules.friendships.entities.IncomingFriendship;
import sk.upjs.ics.vulpix_server.modules.users.UserRepository;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@Repository
@RequiredArgsConstructor
public class FriendshipRepository {
  private final JdbcClient jdbc;

  private static final RowMapper<IncomingFriendship> MAPPER =
      (rs, rn) ->
          new IncomingFriendship(
              rs.getObject("from", UUID.class),
              rs.getObject("username", String.class),
              rs.getObject("avatar_img", UUID.class),
              rs.getObject("friendship_id", UUID.class));

  public boolean sendRequest(UUID from, UUID to) {
    return this.jdbc
            .sql(
                """
                INSERT INTO friendships(user_id_from, user_id_to)
                VALUES (:from, :to)
                """)
            .param("from", from)
            .param("to", to)
            .update()
        > 0;
  }

  public boolean acceptRequest(UUID userId, UUID friendshipId) {
    return this.jdbc
            .sql(
                """
                UPDATE friendships
                SET accepted_at = NOW()
                WHERE user_id_to = :user_id AND id = :friendship_id AND accepted_at IS NULL
                """)
            .param("user_id", userId)
            .param("friendship_id", friendshipId)
            .update()
        > 0;
  }

  public boolean declineRequest(UUID userId, UUID friendshipId) {
    return this.jdbc
            .sql(
                """
                DELETE FROM friendships
                WHERE id = :friendship_id AND user_id_to = :user_id AND accepted_at IS NULL
                """)
            .param("user_id", userId)
            .param("friendship_id", friendshipId)
            .update()
        > 0;
  }

  public boolean removeFriend(UUID userId, UUID friendId) {
    return this.jdbc
            .sql(
                """
                DELETE FROM friendships
                WHERE least(user_id_from, user_id_to) = least(:user_id, :friend_id)
                      AND greatest(user_id_from, user_id_to) = greatest(:user_id, :friend_id)
                      AND accepted_at IS NOT NULL
                """)
            .param("user_id", userId)
            .param("friend_id", friendId)
            .update()
        > 0;
  }

  public boolean existsBetween(UUID a, UUID b) {
    return this.jdbc
        .sql(
            """
            SELECT EXISTS (
                SELECT 1
                FROM friendships
                WHERE least(user_id_from, user_id_to) = least(:a, :b)
                      AND greatest(user_id_from, user_id_to) = greatest(:a, :b)
            )
            """)
        .param("a", a)
        .param("b", b)
        .query(Boolean.class)
        .single();
  }

  public List<User> findFriends(UUID userId) {
    return this.jdbc
        .sql(
            """
            SELECT
                u.id,
                u.username,
                u.email,
                u.password_hash,
                u.avatar_img,
                u.created_at,
                u.deactivated_at,
                u.last_login_at,
                u.last_seen_at
            FROM friendships AS f
            LEFT JOIN users AS u
                ON u.id = CASE
                            WHEN f.user_id_to = :user_id THEN f.user_id_from
                            ELSE f.user_id_to
                          END
            WHERE (f.user_id_from = :user_id OR f.user_id_to = :user_id)
                  AND f.accepted_at IS NOT NULL
                  AND u.deactivated_at IS NULL
            ORDER BY u.last_seen_at DESC
            """)
        .param("user_id", userId)
        .query(UserRepository.MAPPER)
        .list();
  }

  public List<IncomingFriendship> findIncoming(UUID userId) {
    return this.jdbc
        .sql(
            """
            SELECT
                u.id AS "from",
                u.username,
                u.avatar_img,
                f.id AS friendship_id
            FROM friendships AS f
            LEFT JOIN users AS u
                ON u.id = f.user_id_from
            WHERE f.user_id_to = :user_id
                  AND f.accepted_at IS NULL
                  AND u.deactivated_at IS NULL
            ORDER BY f.created_at DESC
            """)
        .param("user_id", userId)
        .query(MAPPER)
        .list();
  }
}
