package sk.upjs.ics.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javafx.stage.Modality;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.chat.ui.ChatController;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.library.ui.AddApplicationController;
import sk.upjs.ics.profile.ui.FriendProfileController;
import sk.upjs.ics.util.fxml.FxmlLoader;
import sk.upjs.ics.util.fxml.Scene;

@Component
@RequiredArgsConstructor
public class Router {
  private final Stage stage;
  private final SessionStore sessionStore;
  private final FxmlLoader loader;

  private final Map<String, Stage> friendWindows = new HashMap<>();

  public void toLogin() {
    new ArrayList<>(friendWindows.values()).forEach(Stage::close);
    loader.open(Scene.LOGIN, stage);
  }

  public void toLibrary() {
    openProtected(Scene.LIBRARY, stage);
  }

  public void toProfile() {
    openProtected(Scene.PROFILE, stage);
  }

  public void toFriends() {
    openProtected(Scene.FRIENDS, stage);
  }

  public void openAddApplication(Runnable onSaved) {
    AddApplicationController c =
        openProtected(Scene.ADD_APPLICATION, openDialog(Scene.ADD_APPLICATION.title()));
    if (c != null) {
      c.setOnSaved(onSaved);
    }
  }

  // Doesn't open the scene if the user is not authenticated
  private <T> T openProtected(Scene scene, Stage target) {
    if (!sessionStore.isAuthenticated()) {
      toLogin();
      return null;
    }
    return loader.open(scene, target);
  }

  private Stage openDialog(String titleKey) {
    Stage dialog = new Stage();
    dialog.initOwner(stage);
    dialog.initModality(Modality.WINDOW_MODAL);
    dialog.setTitle(FxmlLoader.bundle().getString(titleKey));
    return dialog;
  }

  public void openEditApplication(ApplicationDto app, Runnable onSaved) {
    AddApplicationController c = openProtected(Scene.ADD_APPLICATION, openDialog("add.editTitle"));
    if (c != null) {
      c.setOnSaved(onSaved);
      c.edit(app);
    }
  }

  public void openSettings() {
    openProtected(Scene.SETTINGS, openDialog(Scene.SETTINGS.title()));
  }

  public void openChat(UserDto friend) {
    ChatController c = openFriendWindow(Scene.CHAT, friend);
    if (c != null) c.open(friend);
  }

  public void openFriendProfile(UserDto friend) {
    FriendProfileController c = openFriendWindow(Scene.FRIEND_PROFILE, friend);
    if (c != null) c.open(friend);
  }

  private <T> T openFriendWindow(Scene scene, UserDto friend) {
    String key = scene.name() + ":" + friend.id();
    Stage existing = friendWindows.get(key);
    if (existing != null) {
      existing.toFront();
      existing.requestFocus();
      return null;
    }

    Stage window = new Stage();
    window.initOwner(stage);
    window.setTitle(friend.username());
    window.setMinWidth(360);
    window.setMinHeight(420);

    T controller = openProtected(scene, window);
    if (controller == null) return null;

    friendWindows.put(key, window);
    window.setOnHidden(e -> friendWindows.remove(key));
    return controller;
  }
}
