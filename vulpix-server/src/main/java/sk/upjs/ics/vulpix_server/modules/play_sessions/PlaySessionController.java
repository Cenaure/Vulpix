package sk.upjs.ics.vulpix_server.modules.play_sessions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import sk.upjs.ics.dto.play_sessions.PlaySessionDto;
import sk.upjs.ics.dto.play_sessions.RecentActivityDto;
import sk.upjs.ics.vulpix_server.modules.auth.AuthService;
import sk.upjs.ics.vulpix_server.modules.play_sessions.entities.RecentActivity;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@RestController
@RequestMapping("/play-sessions")
@RequiredArgsConstructor
public class PlaySessionController {
  private final PlaySessionService playSessionService;
  private final AuthService authService;

  @PostMapping("/{applicationId}/start")
  @ResponseStatus(HttpStatus.CREATED)
  public PlaySessionDto start(@PathVariable UUID applicationId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.playSessionService.start(applicationId, user.id()).toPlaySessionDto();
  }

  @PostMapping("/{applicationId}/ping")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void ping(@PathVariable UUID applicationId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    this.playSessionService.ping(applicationId, user.id());
  }

  @PostMapping("/{applicationId}/finish")
  public PlaySessionDto finish(@PathVariable UUID applicationId, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.playSessionService.finish(applicationId, user.id()).toPlaySessionDto();
  }

  // recent (last 2 weeks activity)
  @GetMapping("/{userId}/recent")
  public List<RecentActivityDto> recent(
      @PathVariable UUID userId, @AuthenticationPrincipal Jwt jwt) {
    UUID reqUserId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(reqUserId);

    Instant from = Instant.now().minus(2, ChronoUnit.WEEKS);

    return this.playSessionService.recentActivity(userId, user.id(), from).stream()
        .map(RecentActivity::toRecentActivityDto)
        .toList();
  }

  @GetMapping("/{userId}/current")
  public ResponseEntity<RecentActivityDto> current(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID userId) {
    UUID reqUserId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(reqUserId);

    return this.playSessionService
        .currentActivity(userId, user.id())
        .map(RecentActivity::toRecentActivityDto)
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.noContent().build());
  }
}
