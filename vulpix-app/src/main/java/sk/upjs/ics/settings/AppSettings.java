package sk.upjs.ics.settings;

import java.util.List;

public record AppSettings(String language, String theme) {
  public static final List<String> LANGUAGES = List.of("en", "sk", "uk", "ru");
  public static final String DARK = "dark";
  public static final String LIGHT = "light";
}
