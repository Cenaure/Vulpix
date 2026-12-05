package sk.upjs.ics.vulpix_server.modules.applications;

import java.util.Locale;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.BadRequestException;

@Getter
@RequiredArgsConstructor
public enum ImageKind {
  COVER("cover_img"),
  BACKGROUND("background_img"),
  LOGO("logo_img"),
  ICON("icon_img");

  // Only these constants are ever concatenated into SQL, never user input
  private final String column;

  // "cover", "background", "logo", "icon" in URLs
  public static ImageKind fromPath(String value) {
    try {
      return ImageKind.valueOf(value.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new BadRequestException(ApiExceptionCodes.INVALID_IMAGE_KIND);
    }
  }
}
