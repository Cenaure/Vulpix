package sk.upjs.ics.launcher.runners;

import java.util.List;

public record RunnerSpecifications(
    String protonPath, // Can be version
    String winePrefix,
    String launchOptions) {

  // "-windowed -nointro" -> ["-windowed", "-nointro"]
  public List<String> launchArgs() {
    if (launchOptions == null || launchOptions.isBlank()) return List.of();
    return List.of(launchOptions.trim().split("\\s+"));
  }
}
