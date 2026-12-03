package sk.upjs.ics.auth;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.springframework.stereotype.Component;
import sk.upjs.ics.util.AppData;

@Component
public class SystemTokenStore {
  Path File;

  public SystemTokenStore() {
    try {
      File = AppData.configDir("vulpix").resolve("token");
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public void saveToken(String token) {
    try {
      Files.writeString(File, token);
    } catch (IOException e) {
      //      throw new UncheckedIOException(e);
    }
  }

  public Optional<String> loadToken() {
    try {
      return Files.exists(File) ? Optional.of(Files.readString(File).strip()) : Optional.empty();
    } catch (IOException e) {
      //      throw new UncheckedIOException(e);
    }

    return Optional.empty();
  }

  public void deleteToken() {
    try {
      Files.deleteIfExists(File);
    } catch (IOException ignored) {
    }
  }
}
