package sk.upjs.ics.vulpix_server.modules.play_sessions;

import static sk.upjs.ics.vulpix_server.common.utils.MapperHelpers.mapToInstant;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sk.upjs.ics.vulpix_server.modules.play_sessions.entities.PlaySession;
import sk.upjs.ics.vulpix_server.modules.play_sessions.entities.RecentActivity;

@Repository
@RequiredArgsConstructor
public class PlaySessionRepository {
  private final JdbcClient jdbc;

  private static final RowMapper<PlaySession> MAPPER =
      (rs, rn) ->
          new PlaySession(
              rs.getObject("id", UUID.class),
              rs.getObject("application_id", UUID.class),
              mapToInstant(rs, "started_at"),
              mapToInstant(rs, "last_ping_at"),
              mapToInstant(rs, "finished_at"));

  private static final RowMapper<RecentActivity> ACTIVITY_MAPPER =
      (rs, rn) ->
          new RecentActivity(
              rs.getObject("application_id", UUID.class),
              rs.getObject("name", String.class),
              rs.getObject("cover_img", UUID.class),
              rs.getObject("total_played_seconds", Long.class),
              mapToInstant(rs, "last_played_at"),
              rs.getObject("recent_seconds", Long.class));

  public PlaySession create(UUID applicationId) {
    return this.jdbc
        .sql(
            """
            INSERT INTO play_sessions(application_id)
            VALUES (:application_id)
            RETURNING id, application_id, started_at, last_ping_at, finished_at
            """)
        .param("application_id", applicationId)
        .query(MAPPER)
        .single();
  }

  public Optional<PlaySession> ping(UUID applicationId, long timeoutSeconds) {
    return this.jdbc
        .sql(
            """
            UPDATE play_sessions
            SET last_ping_at = now()
            WHERE application_id = :application_id
              AND finished_at IS NULL
              AND last_ping_at >= now() - :timeout * INTERVAL '1 second'
            RETURNING id, application_id, started_at, last_ping_at, finished_at
            """)
        .param("application_id", applicationId)
        .param("timeout", timeoutSeconds)
        .query(MAPPER)
        .optional();
  }

  public Optional<PlaySession> finish(UUID applicationId, long timeoutSeconds) {
    return this.jdbc
        .sql(
            """
            WITH finished AS (
                UPDATE play_sessions
                SET finished_at = LEAST(now(), last_ping_at + :timeout * INTERVAL '1 second')
                WHERE application_id = :application_id AND finished_at IS NULL
                RETURNING id, application_id, started_at, last_ping_at, finished_at
            ), played AS (
                UPDATE applications a
                SET played_seconds = a.played_seconds + EXTRACT(EPOCH FROM (f.finished_at - f.started_at))::BIGINT
                FROM finished f
                WHERE a.id = f.application_id
            )
            SELECT id, application_id, started_at, last_ping_at, finished_at
            FROM finished
            """)
        .param("application_id", applicationId)
        .param("timeout", timeoutSeconds)
        .query(MAPPER)
        .optional();
  }

  // Closes sessions whose client stopped pinging (crash, killed launcher, lost network)
  public int finishStale(long timeoutSeconds) {
    return this.jdbc
        .sql(
            """
            WITH finished AS (
                UPDATE play_sessions
                SET finished_at = last_ping_at
                WHERE finished_at IS NULL
                  AND last_ping_at < now() - :timeout * INTERVAL '1 second'
                RETURNING application_id, started_at, finished_at
            ), played AS (
                SELECT application_id, SUM(EXTRACT(EPOCH FROM (finished_at - started_at)))::BIGINT AS seconds
                FROM finished
                GROUP BY application_id
            )
            UPDATE applications a
            SET played_seconds = a.played_seconds + p.seconds
            FROM played p
            WHERE a.id = p.application_id
            """)
        .param("timeout", timeoutSeconds)
        .update();
  }

  public List<RecentActivity> findRecent(UUID requested, UUID requester) {
    return this.jdbc
        .sql(
            """
            SELECT
                a.id AS application_id,
                a.name,
                a.cover_img,
                a.played_seconds AS total_played_seconds,
                MAX(p.started_at) AS last_played_at,
                SUM(EXTRACT(EPOCH FROM (COALESCE(p.finished_at, p.last_ping_at) - p.started_at)))::BIGINT AS recent_seconds
            FROM play_sessions AS p
            LEFT JOIN applications AS a ON a.id = p.application_id
            WHERE a.user_id = :requested
                  AND (:requested = :requester OR a.is_private = FALSE)
                  AND NOW() - INTERVAL '14 days' <= p.started_at
            GROUP BY a.id
            ORDER BY last_played_at DESC
            """)
        .param("requested", requested)
        .param("requester", requester)
        .query(ACTIVITY_MAPPER)
        .list();
  }

  public Optional<RecentActivity> currentActivity(UUID requested, UUID requester, long timeoutSeconds) {
    return this.jdbc
        .sql(
            """
            SELECT
                a.id AS application_id,
                a.name,
                a.cover_img,
                a.played_seconds AS total_played_seconds,
                p.started_at AS last_played_at,
                EXTRACT(EPOCH FROM (COALESCE(p.finished_at, p.last_ping_at) - p.started_at))::BIGINT AS recent_seconds
            FROM play_sessions as p
            LEFT JOIN applications AS a ON a.id = p.application_id
            WHERE a.user_id = :requested
                      AND (:requested = :requester OR a.is_private = FALSE)
                      AND p.finished_at IS NULL
                      AND p.last_ping_at >= now() - :timeout * INTERVAL '1 second'
            ORDER BY p.started_at DESC LIMIT 1
            """)
        .param("requested", requested)
        .param("requester", requester)
        .param("timeout", timeoutSeconds)
        .query(ACTIVITY_MAPPER)
        .optional();
  }
}
