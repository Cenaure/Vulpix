package sk.upjs.ics.util;

import java.util.Locale;

public enum Os {
  WINDOWS,
  LINUX,
  OTHER;

  private static final Os CURRENT = getOs();

  public static Os current() {
    return CURRENT;
  }

  private static Os getOs() {
    String name = System.getProperty("os.name").toLowerCase(Locale.ROOT);
    if (name.contains("windows")) return WINDOWS;
    if (name.contains("linux")) return LINUX;
    return OTHER;
  }
}
