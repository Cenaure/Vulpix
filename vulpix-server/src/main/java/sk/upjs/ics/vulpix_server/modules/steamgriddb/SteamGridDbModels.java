package sk.upjs.ics.vulpix_server.modules.steamgriddb;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import sk.upjs.ics.dto.application.GameSearchResultDto;

// Response shapes of https://www.steamgriddb.com/api/v2, only the fields we use
public final class SteamGridDbModels {
  private SteamGridDbModels() {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Response<T>(boolean success, T data) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Game(
      long id, String name, Boolean verified, @JsonProperty("release_date") Long releaseDate) {
    public GameSearchResultDto toGameSearchResultDto() {
      return new GameSearchResultDto(
          this.id(),
          this.name(),
          this.verified(),
          this.releaseDate() == null ? null : Instant.ofEpochSecond(this.releaseDate()));
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Image(long id, String url, String mime, Integer width, Integer height) {}
}
