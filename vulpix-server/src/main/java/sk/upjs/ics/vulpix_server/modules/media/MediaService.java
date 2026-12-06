package sk.upjs.ics.vulpix_server.modules.media;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.system.ApplicationHome;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.BadRequestException;
import sk.upjs.ics.vulpix_server.common.exceptions.NotFoundException;

// https://spring.io/guides/gs/uploading-files
// https://github.com/spring-guides/gs-uploading-files
@Service
public class MediaService {
  private final Path rootLocation;
  private final long maxSizeBytes;

  public MediaService(
      @Value("${media.location}") String location,
      @Value("${media.max-size-bytes}") long maxSizeBytes) {
    this.rootLocation = resolveLocation(location);
    this.maxSizeBytes = maxSizeBytes;

    try {
      Files.createDirectories(this.rootLocation);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not initialize media storage", e);
    }
  }

  public UUID save(MultipartFile file) {
    if (file.isEmpty()) throw new BadRequestException(ApiExceptionCodes.INVALID_IMAGE);

    try (InputStream inputStream = file.getInputStream()) {
      return this.save(inputStream);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read uploaded file", e);
    }
  }

  // for images downloaded from SteamGridDB or extracted from an exe
  public UUID save(InputStream inputStream) {
    byte[] bytes;
    try {
      bytes = inputStream.readNBytes(Math.toIntExact(this.maxSizeBytes + 1));
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read image", e);
    }
    if (bytes.length == 0 || bytes.length > this.maxSizeBytes) {
      throw new BadRequestException(ApiExceptionCodes.INVALID_IMAGE);
    }

    ImageFormat format =
        ImageFormat.detect(bytes)
            .orElseThrow(() -> new BadRequestException(ApiExceptionCodes.INVALID_IMAGE));

    UUID id = UUID.randomUUID();
    Path destination = this.rootLocation.resolve(id + "." + format.getExtension());
    try {
      Files.write(destination, bytes, StandardOpenOption.CREATE_NEW);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to store image", e);
    }

    return id;
  }

  public StoredMedia load(UUID id) {
    Path file = this.find(id);
    String fileName = file.getFileName().toString();
    String extension = fileName.substring(fileName.lastIndexOf('.') + 1);
    ImageFormat format =
        ImageFormat.fromExtension(extension)
            .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.MEDIA_NOT_FOUND));

    try {
      Resource resource = new UrlResource(file.toUri());
      if (!resource.isReadable()) throw new NotFoundException(ApiExceptionCodes.MEDIA_NOT_FOUND);
      return new StoredMedia(resource, format);
    } catch (MalformedURLException e) {
      throw new NotFoundException(ApiExceptionCodes.MEDIA_NOT_FOUND);
    }
  }

  public void delete(UUID id) {
    try {
      Files.delete(this.find(id));
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to delete image", e);
    }
  }

  public void deleteIfExists(UUID id) {
    if (id == null) return;
    try {
      this.delete(id);
    } catch (NotFoundException | UncheckedIOException e) {
      // nothing to delete
    }
  }

  private static Path resolveLocation(String location) {
    Path path = Path.of(location);
    if (path.isAbsolute()) return path.normalize();

    Path home = new ApplicationHome(MediaService.class).getDir().toPath();
    Path moduleRoot = home;
    while (moduleRoot != null && !Files.exists(moduleRoot.resolve("build.gradle"))) {
      moduleRoot = moduleRoot.getParent();
    }

    return (moduleRoot != null ? moduleRoot : home).resolve(path).normalize();
  }

  private Path find(UUID id) {
    return Arrays.stream(ImageFormat.values())
        .map(format -> this.rootLocation.resolve(id + "." + format.getExtension()))
        .filter(Files::isRegularFile)
        .findFirst()
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.MEDIA_NOT_FOUND));
  }
}
