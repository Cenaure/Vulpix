package sk.upjs.ics.vulpix_server.modules.steamgriddb;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Response shapes of https://www.steamgriddb.com/api/v2, only the fields we use
public final class SteamGridDbModels {
  private SteamGridDbModels() {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Response<T>(boolean success, T data) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Game(long id) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Image(String url) {}
}
