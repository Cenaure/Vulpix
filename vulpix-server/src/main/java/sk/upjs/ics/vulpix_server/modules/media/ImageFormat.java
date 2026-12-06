package sk.upjs.ics.vulpix_server.modules.media;

import java.util.Arrays;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;

// https://en.wikipedia.org/wiki/List_of_file_signatures
@Getter
@RequiredArgsConstructor
public enum ImageFormat {
  PNG("png", MediaType.IMAGE_PNG),
  JPEG("jpg", MediaType.IMAGE_JPEG),
  WEBP("webp", MediaType.parseMediaType("image/webp")),
  ICO("ico", MediaType.parseMediaType("image/x-icon"));

  private final String extension;
  private final MediaType mediaType;

  public static Optional<ImageFormat> detect(byte[] b) {
    if (startsWith(b, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) return Optional.of(PNG);
    if (startsWith(b, 0xFF, 0xD8, 0xFF)) return Optional.of(JPEG);
    if (startsWith(b, 'R', 'I', 'F', 'F')
        && b.length >= 12
        && b[8] == 'W'
        && b[9] == 'E'
        && b[10] == 'B'
        && b[11] == 'P') return Optional.of(WEBP);
    if (startsWith(b, 0x00, 0x00, 0x01, 0x00)) return Optional.of(ICO);
    return Optional.empty();
  }

  public static Optional<ImageFormat> fromExtension(String extension) {
    return Arrays.stream(values()).filter(f -> f.extension.equals(extension)).findFirst();
  }

  private static boolean startsWith(byte[] bytes, int... signature) {
    if (bytes.length < signature.length) return false;
    for (int i = 0; i < signature.length; i++) {
      if ((bytes[i] & 0xFF) != signature[i]) return false;
    }
    return true;
  }
}
