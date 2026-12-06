package sk.upjs.ics.vulpix_server.modules.applications;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.HttpException;
import sk.upjs.ics.vulpix_server.common.exceptions.NotFoundException;
import sk.upjs.ics.vulpix_server.modules.applications.entities.Application;
import sk.upjs.ics.vulpix_server.modules.media.MediaService;
import sk.upjs.ics.vulpix_server.modules.steamgriddb.SteamGridDbClient;
import sk.upjs.ics.vulpix_server.modules.steamgriddb.SteamGridDbModels.Game;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationImageService {
  private final ApplicationService applicationService;
  private final ApplicationRepository applicationRepository;
  private final MediaService mediaService;
  private final SteamGridDbClient steamGridDbClient;

  public List<Game> search(String term) {
    return this.steamGridDbClient.search(term);
  }

  public Application upload(UUID id, UUID userId, ImageKind kind, MultipartFile file) {
    Application app = this.applicationService.findOwned(id, userId);
    UUID imageId = this.mediaService.save(file);

    return this.replaceImage(app, kind, imageId);
  }

  public Application clear(UUID id, UUID userId, ImageKind kind) {
    Application app = this.applicationService.findOwned(id, userId);

    return this.replaceImage(app, kind, null);
  }

  // Picks images from SteamGridDB
  public Application autoselect(UUID id, UUID userId, Long gameId) {
    Application app = this.applicationService.findOwned(id, userId);
    String name = app.name();

    long steamGridDbGameId =
        Optional.ofNullable(gameId)
            .or(() -> this.search(name).stream().findFirst().map(Game::id))
            .orElseThrow(
                () -> new NotFoundException(ApiExceptionCodes.STEAM_GRID_DB_GAME_NOT_FOUND));

    for (ImageKind kind : ImageKind.values()) {
      Optional<UUID> imageId = this.downloadImage(steamGridDbGameId, kind);
      if (imageId.isPresent()) app = this.replaceImage(app, kind, imageId.get());
    }

    return app;
  }

  // A missing or broken image of one kind shouldn't fail the others
  private Optional<UUID> downloadImage(long gameId, ImageKind kind) {
    return this.steamGridDbClient
        .findImage(gameId, kind)
        .flatMap(
            image -> {
              try {
                return Optional.of(
                    this.steamGridDbClient.download(image.url(), this.mediaService::save));
              } catch (HttpException e) {
                log.warn("Skipping SteamGridDB {} {}: {}", kind, image.url(), e.getCode());
                return Optional.empty();
              }
            });
  }

  private Application replaceImage(Application app, ImageKind kind, UUID imageId) {
    Application updated =
        this.applicationRepository
            .updateImage(app.id(), app.userId(), kind, imageId)
            .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.APPLICATION_NOT_FOUND));

    this.mediaService.deleteIfExists(imageOf(app, kind));
    return updated;
  }

  private static UUID imageOf(Application app, ImageKind kind) {
    return switch (kind) {
      case COVER -> app.coverImg();
      case BACKGROUND -> app.backgroundImg();
      case LOGO -> app.logoImg();
      case ICON -> app.iconImg();
    };
  }
}
