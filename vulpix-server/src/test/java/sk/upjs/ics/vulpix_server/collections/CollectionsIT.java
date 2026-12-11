package sk.upjs.ics.vulpix_server.collections;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;
import sk.upjs.ics.dto.auth.SignInDto;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.dto.collection.AddToCollectionDto;
import sk.upjs.ics.dto.collection.CollectionDto;
import sk.upjs.ics.dto.collection.CollectionWithApplicationsDto;
import sk.upjs.ics.dto.collection.CreateCollectionDto;
import sk.upjs.ics.dto.collection.RemoveFromCollectionDto;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.ITTestConfiguration;
import sk.upjs.ics.vulpix_server.modules.users.UserJsonDataLoader;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("e2e")
@Import(ITTestConfiguration.class)
public class CollectionsIT {
  @Autowired private RestTestClient client;

  @Autowired private JdbcClient jdbc;
  @Autowired private UserJsonDataLoader seedLoader;

  private String ownerToken;
  private String otherToken;

  @BeforeEach
  void resetDatabase() {
    // CASCADE also clears applications and collections
    jdbc.sql("TRUNCATE TABLE users CASCADE").update();
    seedLoader.run();

    this.ownerToken = this.signIn("e2e-test1@test.test", "e2e-01-1234");
    this.otherToken = this.signIn("e2e-test2@test.test", "e2e-02-1234");
  }

  @Test
  void createCollection() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");

    assertThat(collection.id()).isNotNull();
    assertThat(collection.name()).isEqualTo("Favourites");
    assertThat(this.list(this.ownerToken))
        .extracting(CollectionDto::id)
        .containsExactly(collection.id());
    assertThat(this.list(this.otherToken)).isEmpty();
  }

  @Test
  void createDtoValidation() {
    this.client
        .post()
        .uri("/api/collections")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .body(new CreateCollectionDto(""))
        .exchange()
        .expectStatus()
        .isBadRequest();
  }

  @Test
  void getOtherUsersCollection() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");

    this.assertNotFound(collection.id(), this.otherToken);
  }

  @Test
  void addAndRemoveApplications() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");
    ApplicationDto first = this.createApplication(this.ownerToken, "First");
    ApplicationDto second = this.createApplication(this.ownerToken, "Second");

    CollectionWithApplicationsDto added =
        this.addApplications(collection.id(), List.of(first.id(), second.id()));
    assertThat(added.applications())
        .extracting(ApplicationDto::id)
        .containsExactlyInAnyOrder(first.id(), second.id());

    CollectionWithApplicationsDto removed =
        this.client
            .method(HttpMethod.DELETE)
            .uri("/api/collections/%s/applications".formatted(collection.id()))
            .contentType(MediaType.APPLICATION_JSON)
            .headers(headers -> headers.setBearerAuth(this.ownerToken))
            .body(new RemoveFromCollectionDto(List.of(first.id())))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(CollectionWithApplicationsDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(removed).isNotNull();
    assertThat(removed.applications()).extracting(ApplicationDto::id).containsExactly(second.id());
    assertThat(this.get(collection.id()).applications())
        .extracting(ApplicationDto::id)
        .containsExactly(second.id());
  }

  @Test
  void addSameApplicationTwice() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");

    this.addApplications(collection.id(), List.of(app.id()));
    CollectionWithApplicationsDto result = this.addApplications(collection.id(), List.of(app.id()));

    assertThat(result.applications()).hasSize(1);
  }

  @Test
  void addPublicApplicationOfOtherUser() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");
    ApplicationDto app = this.createApplication(this.otherToken, "Game");

    CollectionWithApplicationsDto result = this.addApplications(collection.id(), List.of(app.id()));

    assertThat(result.applications()).extracting(ApplicationDto::id).containsExactly(app.id());
  }

  @Test
  void addPrivateApplicationOfOtherUser() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");
    ApplicationDto app = this.createApplication(this.otherToken, "Game");
    this.client
        .put()
        .uri("/api/applications/%s".formatted(app.id()))
        .contentType(MediaType.APPLICATION_JSON)
        .headers(headers -> headers.setBearerAuth(this.otherToken))
        .body(new UpdateApplicationDto(app.name(), app.protonVersion(), app.launchOptions(), true))
        .exchange()
        .expectStatus()
        .isOk();

    this.client
        .post()
        .uri("/api/collections/%s/applications".formatted(collection.id()))
        .contentType(MediaType.APPLICATION_JSON)
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .body(new AddToCollectionDto(List.of(app.id())))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.APPLICATION_NOT_FOUND.name());

    assertThat(this.get(collection.id()).applications()).isEmpty();
  }

  @Test
  void addToOtherUsersCollection() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");
    ApplicationDto app = this.createApplication(this.otherToken, "Game");

    this.client
        .post()
        .uri("/api/collections/%s/applications".formatted(collection.id()))
        .contentType(MediaType.APPLICATION_JSON)
        .headers(headers -> headers.setBearerAuth(this.otherToken))
        .body(new AddToCollectionDto(List.of(app.id())))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.COLLECTION_NOT_FOUND.name());
  }

  @Test
  void deletedApplicationLeavesCollection() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");
    ApplicationDto app = this.createApplication(this.ownerToken, "Game");
    this.addApplications(collection.id(), List.of(app.id()));

    this.client
        .delete()
        .uri("/api/applications/%s".formatted(app.id()))
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .exchange()
        .expectStatus()
        .isNoContent();

    assertThat(this.get(collection.id()).applications()).isEmpty();
  }

  @Test
  void deleteCollection() {
    CollectionDto collection = this.create(this.ownerToken, "Favourites");

    // Only the owner can delete it
    this.client
        .delete()
        .uri("/api/collections/%s".formatted(collection.id()))
        .headers(headers -> headers.setBearerAuth(this.otherToken))
        .exchange()
        .expectStatus()
        .isNotFound();

    this.client
        .delete()
        .uri("/api/collections/%s".formatted(collection.id()))
        .headers(headers -> headers.setBearerAuth(this.ownerToken))
        .exchange()
        .expectStatus()
        .isNoContent();

    this.assertNotFound(collection.id(), this.ownerToken);
    assertThat(this.list(this.ownerToken)).isEmpty();
  }

  private String signIn(String email, String password) {
    TokenPair tokens =
        this.client
            .post()
            .uri("/api/auth/sign-in")
            .contentType(MediaType.APPLICATION_JSON)
            .body(new SignInDto(email, password, "e2e"))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(TokenPair.class)
            .returnResult()
            .getResponseBody();

    assertThat(tokens).isNotNull();
    return tokens.accessToken();
  }

  private ApplicationDto createApplication(String token, String name) {
    ApplicationDto app =
        this.client
            .post()
            .uri("/api/applications")
            .contentType(MediaType.APPLICATION_JSON)
            .headers(headers -> headers.setBearerAuth(token))
            .body(new CreateApplicationDto(name, "GE-Proton10-1", "%command%"))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(ApplicationDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(app).isNotNull();
    return app;
  }

  private CollectionDto create(String token, String name) {
    CollectionDto collection =
        this.client
            .post()
            .uri("/api/collections")
            .contentType(MediaType.APPLICATION_JSON)
            .headers(headers -> headers.setBearerAuth(token))
            .body(new CreateCollectionDto(name))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(CollectionDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(collection).isNotNull();
    return collection;
  }

  private List<CollectionDto> list(String token) {
    List<CollectionDto> collections =
        this.client
            .get()
            .uri("/api/collections")
            .headers(headers -> headers.setBearerAuth(token))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(new ParameterizedTypeReference<List<CollectionDto>>() {})
            .returnResult()
            .getResponseBody();

    assertThat(collections).isNotNull();
    return collections;
  }

  private CollectionWithApplicationsDto get(UUID id) {
    CollectionWithApplicationsDto collection =
        this.client
            .get()
            .uri("/api/collections/%s".formatted(id))
            .headers(headers -> headers.setBearerAuth(this.ownerToken))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(CollectionWithApplicationsDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(collection).isNotNull();
    return collection;
  }

  private CollectionWithApplicationsDto addApplications(UUID id, List<UUID> applications) {
    CollectionWithApplicationsDto collection =
        this.client
            .post()
            .uri("/api/collections/%s/applications".formatted(id))
            .contentType(MediaType.APPLICATION_JSON)
            .headers(headers -> headers.setBearerAuth(this.ownerToken))
            .body(new AddToCollectionDto(applications))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(CollectionWithApplicationsDto.class)
            .returnResult()
            .getResponseBody();

    assertThat(collection).isNotNull();
    return collection;
  }

  private void assertNotFound(UUID id, String token) {
    this.client
        .get()
        .uri("/api/collections/%s".formatted(id))
        .headers(headers -> headers.setBearerAuth(token))
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo(ApiExceptionCodes.COLLECTION_NOT_FOUND.name());
  }
}
