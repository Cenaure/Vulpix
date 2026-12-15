package sk.upjs.ics.util.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Properties;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.settings.AppSettings;

class ApiErrorMessagesTest {

  @Test
  void usesCodeFromServer() {
    var error = new ApiException(409, ApiExceptionCodes.EMAIL_TAKEN);
    assertEquals("error.EMAIL_TAKEN", ApiErrorMessages.key(error));
  }

  @Test
  void fallsBackToStatusWhenCodeIsMissing() {
    assertEquals("error.BAD_REQUEST", ApiErrorMessages.key(new ApiException(400, null)));
    assertEquals("error.UNAUTHORIZED", ApiErrorMessages.key(new ApiException(401, null)));
    assertEquals("error.SERVER_ERROR", ApiErrorMessages.key(new ApiException(503, null)));
    assertEquals(ApiErrorMessages.UNKNOWN, ApiErrorMessages.key(new ApiException(418, null)));
  }

  @Test
  void mapsNetworkAndUnexpectedErrors() {
    var network = new UncheckedIOException(new IOException("refused"));
    assertEquals("error.NETWORK_ERROR", ApiErrorMessages.key(network));
    assertEquals(ApiErrorMessages.UNKNOWN, ApiErrorMessages.key(new IllegalStateException()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"en", "sk", "ru", "uk"})
  void everyErrorHasTranslation(String lang) throws IOException {
    ResourceBundle bundle = load(lang);

    for (ApiExceptionCodes code : ApiExceptionCodes.values()) {
      String key = "error." + code.name();
      assertTrue(bundle.containsKey(key), "lang_" + lang + " is missing " + key);
    }
    for (int status : new int[] {400, 401, 403, 500}) {
      String key = ApiErrorMessages.key(new ApiException(status, null));
      assertTrue(bundle.containsKey(key), "lang_" + lang + " is missing " + key);
    }
    assertTrue(bundle.containsKey("error.NETWORK_ERROR"));
    assertTrue(bundle.containsKey(ApiErrorMessages.UNKNOWN));
  }

  @ParameterizedTest
  @ValueSource(strings = {"en", "sk", "ru", "uk"})
  void everyThemeIsTranslated(String lang) throws IOException {
    Properties bundle = new Properties();
    try (InputStream in = getClass().getResourceAsStream("/lang_" + lang + ".properties")) {
      bundle.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
    }
    for (String theme : List.of(AppSettings.DARK, AppSettings.LIGHT)) {
      String key = "settings.theme." + theme;
      assertTrue(bundle.containsKey(key), "lang_" + lang + " is missing " + key);
    }
  }

  // Loads one exact file, without ResourceBundle's locale fallback hiding a missing key
  private static ResourceBundle load(String lang) throws IOException {
    try (InputStream in =
        ApiErrorMessagesTest.class.getResourceAsStream("/lang_" + lang + ".properties")) {
      return new PropertyResourceBundle(in);
    }
  }
}
