package sk.upjs.ics.vulpix_server.modules.media;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/media")
@RequiredArgsConstructor
public class MediaController {
  private final MediaService mediaService;

  @GetMapping("/{id}")
  public ResponseEntity<Resource> get(@PathVariable UUID id) {
    StoredMedia media = this.mediaService.load(id);

    return ResponseEntity.ok().contentType(media.format().getMediaType()).body(media.resource());
  }
}
