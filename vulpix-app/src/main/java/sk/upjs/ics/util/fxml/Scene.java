package sk.upjs.ics.util.fxml;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum Scene {
  LOGIN("login.fxml", "", 576d, 1024d),
  LIBRARY("main.fxml", "", 1080d, 1920d),
  PROFILE("profile.fxml", "", 1080d, 1920d),
  ADD_APPLICATION("add-application.fxml", "add.title", 1080d, 1920d),
  SETTINGS("settings.fxml", "settings.title", 1080d, 1920d),
  FRIENDS("friends.fxml", "", 1080d, 1920d),
  CHAT("chat.fxml", "", 1080d, 1920d),
  FRIEND_PROFILE("friend-profile.fxml", "", 1080d, 1920d);

  private final String fxml;
  private final String title_key;
  private final Double maxHeight;
  private final Double maxWidth;

  public String fxml() {
    return fxml;
  }

  public String title() {
    return title_key;
  }

  public Double maxHeight() {
    return maxHeight;
  }

  public Double maxWidth() {
    return maxWidth;
  }
}
