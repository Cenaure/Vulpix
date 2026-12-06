package sk.upjs.ics.util;

import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@NoArgsConstructor
public class TimeFormatter {

  // db stores seconds
  public static String formatSeconds(String str, long seconds) {
    return String.format(str, seconds / 3600, (seconds % 3600) / 60);
  }
}
