package sk.upjs.ics.launcher.proton;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class ProtonVersionScanner {
  static Path home = Path.of(System.getProperty("user.home"));

  static List<Path> knownProtonFolders =
      List.of(
          home.resolve(".local/share/Steam/compatibilitytools.d"),
          home.resolve(".local/share/Steam/steamapps/common"),
          home.resolve(".var/app/com.valvesoftware.Steam/data/Steam/compatibilitytools.d"),
          Path.of("/usr/share/steam/compatibilitytools.d"));

  public static List<ProtonVersion> scan() {
    Map<Path, ProtonVersion> found = new HashMap<>();

    for (Path root : knownProtonFolders) {
      if (!Files.isDirectory(root)) continue;

      try (Stream<Path> dirs = Files.list(root)) {
        dirs.filter(d -> Files.isRegularFile(d.resolve("proton")))
            .forEach(
                d -> {
                  found.putIfAbsent(
                      d.toAbsolutePath(), new ProtonVersion(d.getFileName().toString(), d));
                });
      } catch (IOException ignored) {
      }
    }

    found.put(null, new ProtonVersion("GE-Proton (latest)", null));
    return found.values().stream()
        .sorted(
            Comparator.comparing((ProtonVersion v) -> v.path() != null)
                .thenComparing(ProtonVersion::name, Comparator.reverseOrder()))
        .toList();
  }
}
