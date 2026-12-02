package sk.upjs.ics.util;

import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@NoArgsConstructor
public class TimeFormatter {

  public static String formatMinutes(String str, int minutes) {
    return String.format(str, minutes / 60, minutes % 60);
  }
}
