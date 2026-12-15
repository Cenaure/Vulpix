package sk.upjs.ics;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// Every key used in code (getString("...") / showError("...")) and in FXML (text="%...")
// must exist in every language file, so a typo in a key fails the build instead of the app
public class TranslationKeysTest {
  private static final Pattern JAVA_KEY =
      Pattern.compile("(?:getString|showError)\\(\"([a-zA-Z0-9_.]+)\"\\)");
  private static final Pattern FXML_KEY = Pattern.compile("=\"%([a-zA-Z0-9_.]+)\"");

  @ParameterizedTest
  @ValueSource(strings = {"en", "sk", "ru", "uk"})
  void everyUsedKeyIsTranslated(String lang) throws IOException {
    Properties bundle = new Properties();
    try (InputStream in = getClass().getResourceAsStream("/lang_" + lang + ".properties")) {
      bundle.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
    }

    Set<String> missing = new HashSet<>();
    for (String key : usedKeys()) {
      if (!bundle.containsKey(key)) missing.add(key);
    }
    assertTrue(missing.isEmpty(), "lang_" + lang + " is missing " + missing);
  }

  private static Set<String> usedKeys() throws IOException {
    Set<String> keys = new HashSet<>();
    collect(Path.of("src/main/java"), ".java", JAVA_KEY, keys);
    collect(Path.of("src/main/resources/fxml"), ".fxml", FXML_KEY, keys);
    return keys;
  }

  private static void collect(Path dir, String ext, Pattern pattern, Set<String> keys)
      throws IOException {
    try (Stream<Path> files = Files.walk(dir)) {
      for (Path file : files.filter(f -> f.toString().endsWith(ext)).toList()) {
        Matcher m = pattern.matcher(Files.readString(file));
        while (m.find()) keys.add(m.group(1));
      }
    }
  }
}
