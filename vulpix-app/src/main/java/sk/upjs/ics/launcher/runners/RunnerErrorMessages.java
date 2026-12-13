package sk.upjs.ics.launcher.runners;

import java.text.MessageFormat;
import java.util.ResourceBundle;

public final class RunnerErrorMessages {
  public static final String LAUNCH_FAILED = "error.launchFailed";

  private RunnerErrorMessages() {}

  public static String message(RunnerException error, ResourceBundle bundle) {
    String key = "error.launcher." + error.getCode().name();
    if (!bundle.containsKey(key)) return bundle.getString(LAUNCH_FAILED);
    return MessageFormat.format(bundle.getString(key), error.getArgs());
  }
}
