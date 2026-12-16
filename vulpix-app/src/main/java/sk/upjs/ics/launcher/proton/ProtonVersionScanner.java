package sk.upjs.ics.launcher.proton;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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

  // bare names without a slash, umu-run downloads them on first launch
  static List<ProtonVersion> downloadableVersions =
      List.of(
          new ProtonVersion("GE-Proton (latest)", Path.of("GE-Proton")),
          new ProtonVersion("GE-Proton11-19", Path.of("GE-Proton11-19")),
          new ProtonVersion("GE-Proton10-34", Path.of("GE-Proton10-34")),
          new ProtonVersion("GE-Proton9-27", Path.of("GE-Proton9-27")),
          new ProtonVersion("GE-Proton8-33", Path.of("GE-Proton8-33")),
          new ProtonVersion("GE-Proton7-55", Path.of("GE-Proton7-55")));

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

    List<ProtonVersion> versions = new ArrayList<>(downloadableVersions);
    found.values().stream()
        .sorted(Comparator.comparing(ProtonVersion::name, Comparator.reverseOrder()))
        .forEach(versions::add);
    return versions;
  }
}
