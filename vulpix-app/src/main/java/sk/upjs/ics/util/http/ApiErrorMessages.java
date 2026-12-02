package sk.upjs.ics.util.http;

import java.io.UncheckedIOException;
import java.util.ResourceBundle;

public final class ApiErrorMessages {
  public static final String UNKNOWN = "error.unknown";

  private ApiErrorMessages() {}

  public static String message(Throwable error, ResourceBundle bundle) {
    String key = key(error);
    return bundle.getString(bundle.containsKey(key) ? key : UNKNOWN);
  }

  public static String key(Throwable error) {
    if (error instanceof UncheckedIOException) {
      return "error.NETWORK_ERROR";
    }

    if (error instanceof ApiException apiError) {
      if (apiError.getCode() != null) {
        return "error." + apiError.getCode().name();
      }
      return statusKey(apiError.getStatus());
    }

    return UNKNOWN;
  }

  private static String statusKey(int status) {
    if (status == 400) return "error.BAD_REQUEST";
    if (status == 401) return "error.UNAUTHORIZED";
    if (status == 403) return "error.FORBIDDEN";
    if (status >= 500) return "error.SERVER_ERROR";
    return UNKNOWN;
  }
}
