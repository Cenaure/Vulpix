package sk.upjs.ics.vulpix_server.modules.applications;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;
import sk.upjs.ics.vulpix_server.modules.applications.entities.Application;
import sk.upjs.ics.vulpix_server.modules.auth.AuthService;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@RestController
@RequestMapping("/applications")
@RequiredArgsConstructor
public class ApplicationController {
  private final ApplicationService applicationService;
  private final ApplicationImageService applicationImageService;
  private final AuthService authService;

  // Per user
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ApplicationDto create(
      @Valid @RequestBody CreateApplicationDto dto, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    Application created = applicationService.create(user.id(), dto);

    return created.toApplicationDto();
  }

  @GetMapping
  public List<ApplicationDto> get(@AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    List<Application> apps = this.applicationService.find(user.id());
    return apps.stream().map(Application::toApplicationDto).toList();
  }

  @GetMapping("/{id}")
  public ApplicationDto getById(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.applicationService.findById(id, user.id()).toApplicationDto();
  }

  @PutMapping("/{id}")
  public ApplicationDto update(
      @PathVariable UUID id,
      @Valid @RequestBody UpdateApplicationDto dto,
      @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.applicationService.update(id, user.id(), dto).toApplicationDto();
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    this.applicationService.delete(id, user.id());
  }

  // Images, kind is one of cover, background, logo, icon
  @PutMapping(value = "/{id}/images/{kind}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ApplicationDto uploadImage(
      @PathVariable UUID id,
      @PathVariable String kind,
      @RequestParam("file") MultipartFile file,
      @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.applicationImageService
        .upload(id, user.id(), ImageKind.fromPath(kind), file)
        .toApplicationDto();
  }

  @DeleteMapping("/{id}/images/{kind}")
  public ApplicationDto deleteImage(
      @PathVariable UUID id, @PathVariable String kind, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.applicationImageService
        .clear(id, user.id(), ImageKind.fromPath(kind))
        .toApplicationDto();
  }

  // Without steamGridDbGameId the first SteamGridDB search result for the application name is used
  @PostMapping("/{id}/images/autoselect")
  public ApplicationDto autoselectImages(
      @PathVariable UUID id,
      @RequestParam(required = false) Long steamGridDbGameId,
      @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.applicationImageService
        .autoselect(id, user.id(), steamGridDbGameId)
        .toApplicationDto();
  }

  // Public API
  @GetMapping("/users/{ownerId}")
  public List<ApplicationDto> getByUser(
      @PathVariable UUID ownerId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    List<Application> apps = this.applicationService.findVisible(ownerId, user.id());
    return apps.stream().map(Application::toApplicationDto).toList();
  }
}
