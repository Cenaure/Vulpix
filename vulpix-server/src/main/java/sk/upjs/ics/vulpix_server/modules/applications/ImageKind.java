package sk.upjs.ics.vulpix_server.modules.applications;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ImageKind {
  COVER("cover_img"),
  BACKGROUND("background_img"),
  ICON("icon_img");

  private final String column;
}
