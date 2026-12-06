package sk.upjs.ics.vulpix_server.modules.collections;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sk.upjs.ics.vulpix_server.modules.applications.ApplicationRepository;
import sk.upjs.ics.vulpix_server.modules.applications.entities.Application;
import sk.upjs.ics.vulpix_server.modules.collections.entities.Collection;

@Repository
@RequiredArgsConstructor
public class CollectionRepository {
  private final JdbcClient jdbc;

  private static final RowMapper<Collection> mapper =
      (rs, rn) ->
          new Collection(
              rs.getObject("id", UUID.class),
              rs.getObject("user_id", UUID.class),
              rs.getObject("name", String.class));

  public Collection create(UUID userId, String name) {
    return this.jdbc
        .sql(
            """
            INSERT INTO collections(user_id, name)
            VALUES (:user_id, :name)
            RETURNING id, user_id, name
            """)
        .param("user_id", userId)
        .param("name", name)
        .query(mapper)
        .single();
  }

  public List<Collection> findByUserId(UUID userId) {
    return this.jdbc
        .sql(
            """
            SELECT id, user_id, name
            FROM collections
            WHERE user_id = :user_id
            """)
        .param("user_id", userId)
        .query(mapper)
        .list();
  }

  public Optional<Collection> findById(UUID id) {
    return this.jdbc
        .sql(
            """
            SELECT id, user_id, name
            FROM collections
            WHERE id = :id
            """)
        .param("id", id)
        .query(mapper)
        .optional();
  }

  // Applications of other users that became private are hidden from the requester
  public List<Application> findApplications(UUID collectionId, UUID requesterId) {
    return this.jdbc
        .sql(
            """
            SELECT a.id, a.user_id, a.name, a.played_seconds, a.background_img, a.logo_img, a.icon_img, a.cover_img, a.is_private, a.proton_version, a.launch_options, a.added_at
            FROM applications a
            JOIN collection_applications ca ON ca.application_id = a.id
            WHERE ca.collection_id = :collection_id
              AND (a.is_private = FALSE OR a.user_id = :requester_id)
            """)
        .param("collection_id", collectionId)
        .param("requester_id", requesterId)
        .query(ApplicationRepository.MAPPER)
        .list();
  }

  public void addApplication(UUID collectionId, UUID applicationId) {
    this.jdbc
        .sql(
            """
            INSERT INTO collection_applications(application_id, collection_id)
            VALUES (:application_id, :collection_id)
            ON CONFLICT DO NOTHING
            """)
        .param("application_id", applicationId)
        .param("collection_id", collectionId)
        .update();
  }

  public void removeApplication(UUID collectionId, UUID applicationId) {
    this.jdbc
        .sql(
            """
            DELETE FROM collection_applications
            WHERE application_id = :application_id AND collection_id = :collection_id
            """)
        .param("application_id", applicationId)
        .param("collection_id", collectionId)
        .update();
  }

  public boolean delete(UUID id, UUID userId) {
    return this.jdbc
            .sql(
                """
                DELETE FROM collections
                WHERE id = :id AND user_id = :user_id
                """)
            .param("id", id)
            .param("user_id", userId)
            .update()
        > 0;
  }
}
