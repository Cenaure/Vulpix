package sk.upjs.ics.vulpix_server.modules.steamgriddb;

import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.BadGatewayException;
import sk.upjs.ics.vulpix_server.common.exceptions.NotFoundException;
import sk.upjs.ics.vulpix_server.modules.applications.ImageKind;
import sk.upjs.ics.vulpix_server.modules.steamgriddb.SteamGridDbModels.Game;
import sk.upjs.ics.vulpix_server.modules.steamgriddb.SteamGridDbModels.Image;
import sk.upjs.ics.vulpix_server.modules.steamgriddb.SteamGridDbModels.Response;

// https://www.steamgriddb.com/api/v2
// https://docs.spring.io/spring-framework/reference/integration/rest-clients.html
@Slf4j
@Component
public class SteamGridDbClient {
  private static final String BASE_URL = "https://www.steamgriddb.com/api/v2";

  private final RestClient api;
  private final RestClient cdn;
  private final boolean configured;

  public SteamGridDbClient(@Value("${steam-grid-db.api-key}") String apiKey) {
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(Duration.ofSeconds(5));
    requestFactory.setReadTimeout(Duration.ofSeconds(20));

    this.configured = !apiKey.isBlank();
    this.api =
        RestClient.builder()
            .baseUrl(BASE_URL)
            .requestFactory(requestFactory)
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
            .build();
    this.cdn = RestClient.builder().requestFactory(requestFactory).build();
  }

  // First autocomplete result for the name
  public Optional<Long> findGameId(String name) {
    Response<List<Game>> response =
        this.call(
            () ->
                this.api
                    .get()
                    .uri("/search/autocomplete/{term}", name)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Response<List<Game>>>() {}));

    if (response == null || response.data() == null) return Optional.empty();
    return response.data().stream().findFirst().map(Game::id);
  }

  // Best rated static, non NSFW and non humor PNG or JPEG image of the given kind
  public Optional<String> findImageUrl(long gameId, ImageKind kind) {
    String type =
        switch (kind) {
          case COVER -> "grids";
          case BACKGROUND -> "heroes";
          case ICON -> "icons";
        };
    // Icons are only PNG or ICO on SteamGridDB
    String mimes = kind == ImageKind.ICON ? "image/png" : "image/png,image/jpeg";

    Response<List<Image>> response =
        this.call(
            () ->
                this.api
                    .get()
                    .uri(
                        builder -> {
                          builder
                              .path("/{type}/game/{gameId}")
                              .queryParam("types", "static")
                              .queryParam("mimes", mimes)
                              .queryParam("nsfw", "false")
                              .queryParam("humor", "false")
                              .queryParam("limit", 1);
                          if (kind == ImageKind.COVER) builder.queryParam("dimensions", "600x900");
                          return builder.build(type, gameId);
                        })
                    .retrieve()
                    .body(new ParameterizedTypeReference<Response<List<Image>>>() {}));

    if (response == null || response.data() == null) return Optional.empty();
    return response.data().stream().findFirst().map(Image::url);
  }

  // The body is streamed to the consumer, so MediaService can enforce its size limit
  public <T> T download(String url, Function<InputStream, T> consumer) {
    return this.call(
        () ->
            this.cdn
                .get()
                .uri(URI.create(url))
                .exchange(
                    (request, response) -> {
                      if (!response.getStatusCode().is2xxSuccessful()) {
                        log.warn(
                            "SteamGridDB CDN returned {} for {}", response.getStatusCode(), url);
                        throw new BadGatewayException(ApiExceptionCodes.STEAM_GRID_DB_UNAVAILABLE);
                      }
                      return consumer.apply(response.getBody());
                    }));
  }

  private <T> T call(Supplier<T> request) {
    if (!this.configured) {
      log.warn("STEAM_GRID_DB_API_KEY is not set");
      throw new BadGatewayException(ApiExceptionCodes.STEAM_GRID_DB_UNAVAILABLE);
    }

    try {
      return request.get();
    } catch (HttpClientErrorException.NotFound e) {
      throw new NotFoundException(ApiExceptionCodes.STEAM_GRID_DB_GAME_NOT_FOUND);
    } catch (RestClientException e) {
      log.warn("SteamGridDB request failed", e);
      throw new BadGatewayException(ApiExceptionCodes.STEAM_GRID_DB_UNAVAILABLE);
    }
  }
}
