package sk.upjs.ics.settings;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.springframework.stereotype.Component;
import sk.upjs.ics.util.AppData;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SettingsStore {
  private final JsonMapper mapper = JsonMapper.builder().build();
  private final Path file;
  private AppSettings settings;

  public SettingsStore() throws IOException {
    file = AppData.configDir("vulpix").resolve("settings.json");
    settings = load();
    applyLanguage();
  }

  public AppSettings get() {
    return settings;
  }

  public boolean isLight() {
    return AppSettings.LIGHT.equals(settings.theme());
  }

  public void save(AppSettings newSettings) {
    settings = newSettings;
    try {
      Files.writeString(file, mapper.writeValueAsString(newSettings));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    applyLanguage();
  }

  private AppSettings load() {
    try {
      if (Files.exists(file)) {
        AppSettings saved = mapper.readValue(Files.readString(file), AppSettings.class);
        if (AppSettings.LANGUAGES.contains(saved.language())) {
          return saved;
        }
      }
    } catch (IOException | RuntimeException e) {

    }
    return new AppSettings(systemLanguage(), AppSettings.DARK);
  }

  private static String systemLanguage() {
    String lang = Locale.getDefault().getLanguage();
    return AppSettings.LANGUAGES.contains(lang) ? lang : "en";
  }

  private void applyLanguage() {
    Locale.setDefault(Locale.of(settings.language()));
  }
}
