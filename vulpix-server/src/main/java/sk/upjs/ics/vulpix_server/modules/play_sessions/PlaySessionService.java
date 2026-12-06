package sk.upjs.ics.vulpix_server.modules.play_sessions;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.ConflictException;
import sk.upjs.ics.vulpix_server.common.exceptions.NotFoundException;
import sk.upjs.ics.vulpix_server.modules.applications.ApplicationService;
import sk.upjs.ics.vulpix_server.modules.play_sessions.entities.PlaySession;
import sk.upjs.ics.vulpix_server.modules.play_sessions.entities.RecentActivity;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlaySessionService {
  private final PlaySessionRepository playSessionRepository;
  private final ApplicationService applicationService;

  @Value("${play-sessions.ping-timeout-seconds}")
  private long pingTimeoutSeconds;

  @Transactional
  public PlaySession start(UUID applicationId, UUID userId) {
    this.applicationService.findOwned(applicationId, userId);

    // A crashed session would otherwise block the unique index until the scheduler runs
    this.playSessionRepository.finishStale(this.pingTimeoutSeconds);

    try {
      return this.playSessionRepository.create(applicationId);
    } catch (DuplicateKeyException e) {
      throw new ConflictException(ApiExceptionCodes.PLAY_SESSION_ALREADY_STARTED);
    }
  }

  public PlaySession ping(UUID applicationId, UUID userId) {
    this.applicationService.findOwned(applicationId, userId);

    return this.playSessionRepository
        .ping(applicationId, this.pingTimeoutSeconds)
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.PLAY_SESSION_NOT_FOUND));
  }

  public PlaySession finish(UUID applicationId, UUID userId) {
    this.applicationService.findOwned(applicationId, userId);

    return this.playSessionRepository
        .finish(applicationId, this.pingTimeoutSeconds)
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.PLAY_SESSION_NOT_FOUND));
  }

  public List<RecentActivity> recentActivity(UUID requestedId, UUID requesterId) {
    return this.playSessionRepository.findRecent(requestedId, requesterId);
  }

  public Optional<RecentActivity> currentActivity(UUID requestedId, UUID requesterId) {
    return this.playSessionRepository.currentActivity(requestedId, requesterId, this.pingTimeoutSeconds);
  }

  @Scheduled(fixedDelayString = "${play-sessions.cleanup-delay-ms}")
  public void finishStale() {
    int finished = this.playSessionRepository.finishStale(this.pingTimeoutSeconds);
    if (finished > 0) log.debug("Finished stale play sessions of {} applications", finished);
  }
}
