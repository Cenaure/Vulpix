package sk.upjs.ics.vulpix_server.modules.applications;

import static sk.upjs.ics.vulpix_server.common.utils.MapperHelpers.mapToInstant;

import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sk.upjs.ics.vulpix_server.modules.applications.entities.Application;

@Repository
@RequiredArgsConstructor
public class ApplicationRepository {
  private final JdbcClient jdbc;

  private static final RowMapper<Application> mapper =
      (rs, rn) ->
          new Application(
              rs.getObject("id", UUID.class),
              rs.getObject("user_id", UUID.class),
              rs.getObject("name", String.class),
              rs.getObject("played_seconds", Long.class),
              rs.getObject("background_img", UUID.class),
              rs.getObject("logo_img", UUID.class),
              rs.getObject("icon_img", UUID.class),
              rs.getObject("cover_img", UUID.class),
              rs.getObject("is_private", Boolean.class),
              rs.getObject("proton_version", String.class),
              rs.getObject("launch_options", String.class),
              mapToInstant(rs, "added_at"));

  public Application create(UUID userId, String name, String protonVersion, String launchOptions) {
    return this.jdbc
        .sql(
            """
            INSERT INTO applications(user_id, name, proton_version, launch_options)
            VALUES (:user_id, :name, :proton_version, :launch_options)
            RETURNING id, user_id, name, played_seconds, background_img, logo_img, icon_img, cover_img, is_private, proton_version, launch_options, added_at
            """)
        .param("user_id", userId)
        .param("name", name)
        .param("proton_version", protonVersion)
        .param("launch_options", launchOptions)
        .query(mapper)
        .single();
  }

  public List<Application> findByUserId(UUID userId) {
    return this.jdbc
        .sql(
            """
            SELECT id, user_id, name, played_seconds, background_img, logo_img, icon_img, cover_img, is_private, proton_version, launch_options, added_at
            FROM applications
            WHERE user_id = :user_id
            """)
        .param("user_id", userId)
        .query(mapper)
        .list();
  }

  public List<Application> findPublicByUserId(UUID userId) {
    return this.jdbc
        .sql(
            """
            SELECT id, user_id, name, played_seconds, background_img, logo_img, icon_img, cover_img, is_private, proton_version, launch_options, added_at
            FROM applications
            WHERE user_id = :user_id AND is_private = FALSE
            """)
        .param("user_id", userId)
        .query(mapper)
        .list();
  }

  public Optional<Application> findById(UUID id) {
    return this.jdbc
        .sql(
            """
            SELECT id, user_id, name, played_seconds, background_img, logo_img, icon_img, cover_img, is_private, proton_version, launch_options, added_at
            FROM applications
            WHERE id = :id
            """)
        .param("id", id)
        .query(mapper)
        .optional();
  }

  public Optional<Application> update(
      UUID id,
      UUID userId,
      String name,
      String protonVersion,
      String launchOptions,
      Boolean isPrivate) {
    return this.jdbc
        .sql(
            """
            UPDATE applications
            SET name = :name, proton_version = :proton_version, launch_options = :launch_options, is_private = :is_private
            WHERE id = :id AND user_id = :user_id
            RETURNING id, user_id, name, played_seconds, background_img, logo_img, icon_img, cover_img, is_private, proton_version, launch_options, added_at
            """)
        .param("id", id)
        .param("user_id", userId)
        .param("name", name)
        .param("proton_version", protonVersion)
        .param("launch_options", launchOptions)
        .param("is_private", isPrivate)
        .query(mapper)
        .optional();
  }

  public boolean delete(UUID id, UUID userId) {
    return this.jdbc
            .sql(
                """
                DELETE FROM applications
                WHERE id = :id AND user_id = :user_id
                """)
            .param("id", id)
            .param("user_id", userId)
            .update()
        > 0;
  }

  // imageId may be null to clear the image
  public Optional<Application> updateImage(UUID id, UUID userId, ImageKind kind, UUID imageId) {
    return this.jdbc
        .sql(
            """
            UPDATE applications
            SET %s = :image_id
            WHERE id = :id AND user_id = :user_id
            RETURNING id, user_id, name, played_seconds, background_img, logo_img, icon_img, cover_img, is_private, proton_version, launch_options, added_at
            """
                .formatted(kind.getColumn()))
        .param("id", id)
        .param("user_id", userId)
        .param("image_id", imageId, Types.OTHER)
        .query(mapper)
        .optional();
  }
}
