package sk.upjs.ics.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import org.springframework.stereotype.Component;

@Component
public class AppData {

  public static Path configDir(String appName) throws IOException {
    Os os = Os.current();

    Path base =
        switch (os) {
          case LINUX -> {
            String xdg = System.getenv("XDG_CONFIG_HOME");
            yield (xdg != null && !xdg.isBlank()) ? Path.of(xdg) : home().resolve(".config");
          }
          case WINDOWS -> {
            String appData = System.getenv("APPDATA");
            yield (appData != null && !appData.isBlank())
                ? Path.of(appData)
                : home().resolve("AppData").resolve("Roaming");
          }
          case OTHER -> throw new IllegalStateException("Unsupported OS");
        };

    Path dir = base.resolve(appName);
    Files.createDirectories(dir);
    restrictToOwner(dir);
    return dir;
  }

  // /home/user or C://users/user
  private static Path home() {
    return Path.of(System.getProperty("user.home"));
  }

  private static void restrictToOwner(Path path) {
    try {
      Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rwx------"));
    } catch (UnsupportedOperationException | IOException ignored) {

    }
  }
}
