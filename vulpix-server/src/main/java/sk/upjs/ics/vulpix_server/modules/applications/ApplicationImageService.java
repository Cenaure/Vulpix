package sk.upjs.ics.vulpix_server.modules.applications;

import java.io.UncheckedIOException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sk.upjs.ics.vulpix_server.common.exceptions.HttpException;
import sk.upjs.ics.vulpix_server.modules.applications.entities.Application;
import sk.upjs.ics.vulpix_server.modules.media.MediaService;
import sk.upjs.ics.vulpix_server.modules.steamgriddb.SteamGridDbClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationImageService {
  private final ApplicationRepository applicationRepository;
  private final MediaService mediaService;
  private final SteamGridDbClient steamGridDbClient;

  // Picks images of a new application from the first SteamGridDB result for its name
  public Application autoselect(Application app) {
    Optional<Long> gameId = this.findGameId(app.name());
    if (gameId.isEmpty()) return app;

    for (ImageKind kind : ImageKind.values()) {
      Optional<UUID> imageId = this.downloadImage(gameId.get(), kind);
      if (imageId.isEmpty()) continue;

      app =
          this.applicationRepository
              .updateImage(app.id(), app.userId(), kind, imageId.get())
              .orElse(app);
    }

    return app;
  }

  private Optional<Long> findGameId(String name) {
    try {
      return this.steamGridDbClient.findGameId(name);
    } catch (HttpException e) {
      log.warn("SteamGridDB search for {} failed: {}", name, e.getCode());
      return Optional.empty();
    }
  }

  // A missing or broken image of one kind shouldn't fail the others
  private Optional<UUID> downloadImage(long gameId, ImageKind kind) {
    try {
      return this.steamGridDbClient
          .findImageUrl(gameId, kind)
          .map(url -> this.steamGridDbClient.download(url, this.mediaService::save));
    } catch (HttpException | UncheckedIOException e) {
      log.warn("Skipping SteamGridDB {} of game {}: {}", kind, gameId, e.getMessage());
      return Optional.empty();
    }
  }
}
