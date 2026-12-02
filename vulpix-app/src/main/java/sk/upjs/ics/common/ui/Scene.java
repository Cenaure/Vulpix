package sk.upjs.ics.common.ui;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum Scene {
  LOGIN("login.fxml", ""),
  LIBRARY("library.fxml", ""),
  PROFILE("profile.fxml", ""),
  ADD_APPLICATION("add_application.fxml", "add.title");

  private final String fxml;
  private final String title_key;

  public String fxml() {
    return fxml;
  }

  public String title() {
    return title_key;
  }
}
