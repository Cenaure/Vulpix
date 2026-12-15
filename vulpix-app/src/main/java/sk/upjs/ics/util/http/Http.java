package sk.upjs.ics.util.http;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.dto.auth.RefreshDto;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class Http {
  public static final String BASE_URL =
      System.getProperty("vulpix.api.url", "http://localhost:5000/api");

  private final HttpClient client =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

  private final JsonMapper mapper =
      JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

  private final SessionStore sessionStore;

  // region: # Public API

  public <T> T get(String path, Class<T> responseType) {
    return send(() -> request(path).GET(), responseType);
  }

  public <T> T post(String path, Object body, Class<T> responseType) {
    return send(() -> request(path).POST(json(body)), responseType);
  }

  /** POST without a response body (e.g. 204 No Content). */
  public void post(String path, Object body) {
    send(() -> request(path).POST(json(body)), Void.class);
  }

  /** POST with neither request nor response body. */
  public void post(String path) {
    send(() -> request(path).POST(HttpRequest.BodyPublishers.noBody()), Void.class);
  }

  /** POST without a request body, with a response body. */
  public <T> T post(String path, Class<T> responseType) {
    return send(() -> request(path).POST(HttpRequest.BodyPublishers.noBody()), responseType);
  }

  public <T> T put(String path, Object body, Class<T> responseType) {
    return send(() -> request(path).PUT(json(body)), responseType);
  }

  /** DELETE without a response body (204 No Content). */
  public void delete(String path) {
    send(() -> request(path).DELETE(), Void.class);
  }

  /** DELETE with a request body and a response body. */
  public <T> T delete(String path, Object body, Class<T> responseType) {
    return send(() -> request(path).method("DELETE", json(body)), responseType);
  }

  /** PATCH with a multipart/form-data body containing a single file part. */
  public <T> T patchFile(
      String path, String partName, String fileName, byte[] content, Class<T> responseType) {
    String boundary = "vulpix-" + UUID.randomUUID();
    byte[] body = multipartFile(boundary, partName, fileName, content);
    return send(
        () ->
            request(path)
                .setHeader("Content-Type", "multipart/form-data; boundary=" + boundary)
                .method("PATCH", HttpRequest.BodyPublishers.ofByteArray(body)),
        responseType);
  }

  // endregion: # Public API

  // region: # Internals

  private HttpRequest.Builder request(String path) {
    HttpRequest.Builder builder =
        HttpRequest.newBuilder(URI.create(BASE_URL + path))
            .timeout(Duration.ofSeconds(15))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json");

    sessionStore
        .getTokenPair()
        .map(TokenPair::accessToken)
        .ifPresent(token -> builder.header("Authorization", "Bearer " + token));

    return builder;
  }

  private HttpRequest.BodyPublisher json(Object body) {
    return HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
  }

  private byte[] multipartFile(String boundary, String partName, String fileName, byte[] content) {
    String head =
        "--"
            + boundary
            + "\r\n"
            + "Content-Disposition: form-data; name=\""
            + partName
            + "\"; filename=\""
            + fileName
            + "\"\r\n"
            + "Content-Type: application/octet-stream\r\n\r\n";
    String tail = "\r\n--" + boundary + "--\r\n";

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    out.writeBytes(head.getBytes(StandardCharsets.UTF_8));
    out.writeBytes(content);
    out.writeBytes(tail.getBytes(StandardCharsets.UTF_8));
    return out.toByteArray();
  }

  private <T> T send(Supplier<HttpRequest.Builder> builder, Class<T> responseType) {
    HttpResponse<String> response = execute(builder.get());
    if (response.statusCode() == 401 && tryRefresh()) {
      response = execute(builder.get());
    }

    int status = response.statusCode();

    if (status < 200 || status >= 300) {
      throw new ApiException(status, parseErrorCode(status, response.body()));
    }

    if (responseType == Void.class || response.body().isEmpty()) {
      return null;
    }
    return mapper.readValue(response.body(), responseType);
  }

  // Server sends errors as {"code": "EMAIL_TAKEN"}, see HttpExceptionHandler on the server
  private ApiExceptionCodes parseErrorCode(int status, String body) {
    try {
      JsonNode code = mapper.readTree(body).get("code");
      if (code != null) {
        return ApiExceptionCodes.valueOf(code.asString());
      }
    } catch (JacksonException | IllegalArgumentException ignored) {

    }

    return status == 401 ? ApiExceptionCodes.UNAUTHORIZED : null;
  }

  private boolean tryRefresh() {
    Optional<String> refreshToken = sessionStore.getTokenPair().map(TokenPair::refreshToken);
    if (refreshToken.isEmpty()) return false;

    HttpResponse<String> response =
        execute(request("/auth/refresh").POST(json(new RefreshDto(refreshToken.get()))));
    if (response.statusCode() != 200) {
      sessionStore.clearSession();
      return false;
    }
    TokenPair tokens = mapper.readValue(response.body(), TokenPair.class);
    sessionStore.setSession(tokens, sessionStore.getUserProfile().orElse(null));
    return true;
  }

  private HttpResponse<String> execute(HttpRequest.Builder builder) {
    HttpRequest request = builder.build();
    try {
      return client.send(request, HttpResponse.BodyHandlers.ofString());
    } catch (IOException e) {
      throw new UncheckedIOException("Server is unreachable: " + request.uri(), e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Request interrupted: " + request.uri(), e);
    }
  }
  // endregion: # Internals
}
