package sk.upjs.ics.vulpix_server.modules.chats;


import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sk.upjs.ics.vulpix_server.modules.chats.entities.Chat;
import sk.upjs.ics.vulpix_server.modules.chats.entities.Message;

import static sk.upjs.ics.vulpix_server.common.utils.MapperHelpers.mapToInstant;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class ChatRepository {
    private final JdbcClient jdbc;

    private static final RowMapper<Chat> CHAT_MAPPER =
            (rs, rn) ->
                    new Chat(
                            rs.getObject("id", UUID.class),
                            rs.getObject("friend_id", UUID.class),
                            rs.getObject("username", String.class),
                            rs.getObject("avatar_img", UUID.class),
                            rs.getObject("unread_messages", Long.class),
                            mapToInstant(rs, "last_message_at")
                    );

    private static final RowMapper<Message> MESSAGE_MAPPER =
            (rs, rn) ->
                    new Message(
                            rs.getObject("id", UUID.class),
                            rs.getObject("chat_id", UUID.class),
                            rs.getObject("author_id", UUID.class),
                            rs.getObject("content", String.class),
                            mapToInstant(rs, "sent_at")
                    );

    public boolean areFriends(UUID a, UUID b) {
        return this.jdbc.sql(
                        """
                                SELECT EXISTS (
                                    SELECT 1 FROM friendships
                                             WHERE least(user_id_from, user_id_to) = least(:a, :b)
                                             AND greatest(user_id_from, user_id_to) = greatest(:a,:b)
                                             AND accepted_at IS NOT NULL
                                )
                                """
                )
                .param("a", a)
                .param("b", b)
                .query(Boolean.class)
                .single();
    }

    public void createIfMissing(UUID userId, UUID friendID) {
        this.jdbc.sql(
                        """
                                INSERT INTO chats(user_a_id, user_b_id)
                                VALUES (:user_id, :friend_id)
                                ON CONFLICT DO NOTHING 
                                """
                )
                .param("user_id", userId)
                .param("friend_id", friendID)
                .update();
    }

    public Optional<UUID> findIdBetween(UUID a, UUID b) {
        return this.jdbc.sql(
                        """
                                SELECT id FROM chats
                                WHERE least(user_a_id, user_b_id) == least(:a, :b)
                                AND greatest(user_a_id, User_b_id) == greatest(:a, :b)
                                """
                )
                .param("a", a)
                .param("b", b)
                .query(UUID.class)
                .optional();
    }

    public List<Chat> findChats(UUID userId) {
        return this.jdbc.sql(
                        """
                                SELECT c.id, u.id as friend_id, u.username, u.avatar_img,
                                (
                                    SELECT count(*) FROM messages AS m
                                    WHERE m.chat_id = c.id
                                    AND m.author_id <> user_id
                                    AND(
                                    CASE
                                        WHEN c.user_a_id = :user_id THEN c.user_a_last_read_at
                                        ELSE c.user_b_last_read_at
                                    END IS NULL
                                        OR m.sent_at > 
                                           CASE 
                                            WHEN c.user_a_id = :user_id THEN c.user_a_last_read_at
                                            ELSE c.user_b_last_read_at
                                        END
                                    )
                                ) as unread_messages,
                                    (SELECT max(m.sent_at FROM messages AS m 
                                            WHERE m.chat_id = c.id)
                                         ) AS last_message_at
                                FROM chats c 
                                LEFT JOIN users u 
                                    ON u.id = CASE
                                                WHEN c.user_a_id = :user_b_id 
                                                THEN c.user_b_id
                                                ELSE c.user_a_id
                                            END
                                WHERE (c.user_a_id = :user_id OR c.user_b_id = :user_id)
                                AND u.deactivated_at IS NULL
                                ORDER BY last_message_at DESC  NULLS LAST 
                                """
                )
                .param("user_id", userId)
                .query(CHAT_MAPPER)
                .list();
    }

    public List<Message> findMessages(UUID chatId, UUID beforeId, int limit) {
        return this.jdbc
                .sql(
                        """
                                SELECT id, chat_id, author_id, content, sent_at
                                FROM (
                                    SELECT id, chat_id, author_id, content, sent_at
                                    FROM messages
                                    WHERE chat_id = :chat_id
                                          AND (CAST(:before_id AS UUID) IS NULL OR id < CAST(:before_id AS UUID))
                                    ORDER BY id DESC
                                    LIMIT :limit
                                ) AS page
                                ORDER BY id
                                """)
                .param("chat_id", chatId)
                .param("before_id", beforeId)
                .param("limit", limit)
                .query(MESSAGE_MAPPER)
                .list();
    }

    public Message create(UUID chatId, UUID authorId, String content) {
        return this.jdbc
                .sql(
                        """
                        INSERT INTO messages(chat_id, author_id, content)
                        VALUES (:chat_id, :author_id, :content)
                        RETURNING id, chat_id, author_id, content, sent_at
                        """)
                .param("chat_id", chatId)
                .param("author_id", authorId)
                .param("content", content)
                .query(MESSAGE_MAPPER)
                .single();
    }
    public boolean markRead(UUID chatId, UUID userId) {
        return this.jdbc
                .sql(
                        """
                        UPDATE chats
                        SET user_a_last_read_at = CASE
                                                      WHEN user_a_id = :user_id THEN now()
                                                      ELSE user_a_last_read_at
                                                  END,
                            user_b_last_read_at = CASE
                                                      WHEN user_b_id = :user_id THEN now()
                                                      ELSE user_b_last_read_at
                                                  END
                        WHERE id = :chat_id
                        """)
                .param("chat_id", chatId)
                .param("user_id", userId)
                .update()
                > 0;
    }

}
