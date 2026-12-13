package sk.upjs.ics.util.fxml;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import javafx.fxml.FXMLLoader;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.stereotype.Component;
import sk.upjs.ics.settings.SettingsStore;

@Component
@RequiredArgsConstructor
public class FxmlLoader {
  private final AnnotationConfigApplicationContext ctx;
  private final SettingsStore settingsStore;

  public <T> T open(Scene window, Stage stage) {
    try {
      FXMLLoader loader =
          new FXMLLoader(
              FxmlLoader.class.getResource("/fxml/" + window.fxml()), FxmlLoader.bundle());
      loader.setControllerFactory(ctx::getBean);

      javafx.scene.Scene scene = new javafx.scene.Scene(loader.load());

      List<String> stylesheets =
          List.of(
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/theme.css"))
                  .toExternalForm(),
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/components.css"))
                  .toExternalForm(),
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/utilities.css"))
                  .toExternalForm(),
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/components/button.css"))
                  .toExternalForm(),
              Objects.requireNonNull(
                      FxmlLoader.class.getResource("/css/components/context-menu.css"))
                  .toExternalForm(),
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/components/list-view.css"))
                  .toExternalForm(),
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/components/combo-box.css"))
                  .toExternalForm(),
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/components/field.css"))
                  .toExternalForm(),
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/components/table-view.css"))
                  .toExternalForm());

      scene.getStylesheets().addAll(stylesheets);
      if (settingsStore.isLight()) {
        scene.getRoot().getStyleClass().add("light");
      }

      if (stage.getOwner() == null) {
        stage.setMinWidth(1024);
        stage.setMinHeight(576);
      }

      stage.setMaxHeight(window.maxHeight());
      stage.setMaxWidth(window.maxWidth());

      stage.setScene(scene);
      stage.show();

      return loader.getController();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static void loadComponent(String fxml, Object root) {
    FXMLLoader loader =
        new FXMLLoader(
            FxmlLoader.class.getResource("/fxml/components/" + fxml), FxmlLoader.bundle());
    loader.setRoot(root);
    loader.setController(root);

    try {
      loader.load();
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  public static ResourceBundle bundle() {
    return ResourceBundle.getBundle("lang", Locale.getDefault());
  }
}
