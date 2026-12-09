package sk.upjs.ics.vulpix_server.modules.applications;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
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
