package sk.upjs.ics.util;

import javafx.stage.Modality;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.common.ui.FxmlLoader;
import sk.upjs.ics.common.ui.Scene;
import sk.upjs.ics.library.ui.AddApplicationController;

@Component
@RequiredArgsConstructor
public class Router {
  private final Stage stage;
  private final SessionStore sessionStore;
  private final FxmlLoader loader;

  public void toLogin() {
    loader.open(Scene.LOGIN.fxml(), stage);
  }

  public void toLibrary() {
    openProtected(Scene.LIBRARY, stage);
  }

  public void toProfile() {
    openProtected(Scene.PROFILE, stage);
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
    return loader.open(scene.fxml(), target);
  }

  private Stage openDialog(String titleKey) {
    Stage dialog = new Stage();
    dialog.initOwner(stage);
    dialog.initModality(Modality.WINDOW_MODAL);
    dialog.setTitle(FxmlLoader.bundle().getString(titleKey));
    return dialog;
  }
}
