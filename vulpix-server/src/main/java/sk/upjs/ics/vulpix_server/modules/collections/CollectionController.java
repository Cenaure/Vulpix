package sk.upjs.ics.vulpix_server.modules.collections;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import sk.upjs.ics.dto.collection.AddToCollectionDto;
import sk.upjs.ics.dto.collection.CollectionDto;
import sk.upjs.ics.dto.collection.CollectionWithApplicationsDto;
import sk.upjs.ics.dto.collection.CreateCollectionDto;
import sk.upjs.ics.dto.collection.RemoveFromCollectionDto;
import sk.upjs.ics.vulpix_server.modules.auth.AuthService;
import sk.upjs.ics.vulpix_server.modules.collections.entities.Collection;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@RestController
@RequestMapping("/collections")
@RequiredArgsConstructor
public class CollectionController {
  private final CollectionService collectionService;
  private final AuthService authService;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public CollectionDto create(
      @Valid @RequestBody CreateCollectionDto dto, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.collectionService.create(user.id(), dto).toCollectionDto();
  }

  @GetMapping
  public List<CollectionDto> get(@AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.collectionService.find(user.id()).stream()
        .map(Collection::toCollectionDto)
        .toList();
  }

  @GetMapping("/{id}")
  public CollectionWithApplicationsDto getById(
      @PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    Collection collection = this.collectionService.findOwned(id, user.id());
    return this.withApplications(collection, user.id());
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    this.collectionService.delete(id, user.id());
  }

  @PostMapping("/{id}/applications")
  public CollectionWithApplicationsDto addApplications(
      @PathVariable UUID id,
      @Valid @RequestBody AddToCollectionDto dto,
      @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    Collection collection = this.collectionService.addApplications(id, user.id(), dto);
    return this.withApplications(collection, user.id());
  }

  @DeleteMapping("/{id}/applications")
  public CollectionWithApplicationsDto removeApplications(
      @PathVariable UUID id,
      @Valid @RequestBody RemoveFromCollectionDto dto,
      @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    Collection collection = this.collectionService.removeApplications(id, user.id(), dto);
    return this.withApplications(collection, user.id());
  }

  private CollectionWithApplicationsDto withApplications(Collection collection, UUID userId) {
    return collection.toCollectionDto(
        this.collectionService.findApplications(collection.id(), userId));
  }
}
