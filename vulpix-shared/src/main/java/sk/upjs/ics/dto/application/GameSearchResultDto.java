package sk.upjs.ics.dto.application;

import java.time.Instant;

// A game found on SteamGridDB, id is passed back to autoselect images for the confirmed game
public record GameSearchResultDto(Long id, String name, Boolean verified, Instant releaseDate) {}
