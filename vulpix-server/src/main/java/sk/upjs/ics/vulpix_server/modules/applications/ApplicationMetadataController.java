package sk.upjs.ics.vulpix_server.modules.applications;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sk.upjs.ics.dto.application.GameSearchResultDto;
import sk.upjs.ics.vulpix_server.modules.steamgriddb.SteamGridDbModels.Game;

// Metadata
// SteamGridDB layer, images themselves are served by MediaController
@RestController
@RequestMapping("/application-metadata")
@RequiredArgsConstructor
public class ApplicationMetadataController {
  private final ApplicationImageService applicationImageService;

  // SteamGridDB autocomplete, for the user to confirm which game an application is
  @GetMapping("/search")
  public List<GameSearchResultDto> search(@RequestParam String q) {
    return this.applicationImageService.search(q).stream()
        .map(Game::toGameSearchResultDto)
        .toList();
  }
}
