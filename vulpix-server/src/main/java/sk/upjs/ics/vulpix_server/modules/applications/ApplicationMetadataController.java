package sk.upjs.ics.vulpix_server.modules.applications;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sk.upjs.ics.dto.application.GameSearchResultDto;
import sk.upjs.ics.vulpix_server.modules.media.MediaService;
import sk.upjs.ics.vulpix_server.modules.media.StoredMedia;
import sk.upjs.ics.vulpix_server.modules.steamgriddb.SteamGridDbModels.Game;

// Metadata / images
// SteamGridDB layer
@RestController
@RequestMapping("/application-metadata")
@RequiredArgsConstructor
public class ApplicationMetadataController {
  private final ApplicationImageService applicationImageService;
  private final MediaService mediaService;

  // A stored image never changes (a new image gets a new UUID), so clients may cache it forever
  @GetMapping("/image/{id}")
  public ResponseEntity<Resource> getImage(@PathVariable UUID id) {
    StoredMedia media = this.mediaService.load(id);

    return ResponseEntity.ok()
        .contentType(media.format().getMediaType())
        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
        .body(media.resource());
  }

  // SteamGridDB autocomplete, for the user to confirm which game an application is
  @GetMapping("/search")
  public List<GameSearchResultDto> search(@RequestParam String q) {
    return this.applicationImageService.search(q).stream()
        .map(Game::toGameSearchResultDto)
        .toList();
  }
}
