package sk.upjs.ics.common.ui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FxmlLoader {
  private final AnnotationConfigApplicationContext ctx;

  public <T> T open(String fxml, Stage stage) {
    try {
      FXMLLoader loader =
          new FXMLLoader(FxmlLoader.class.getResource("/fxml/" + fxml), FxmlLoader.bundle());
      loader.setControllerFactory(ctx::getBean);

      Scene scene = new Scene(loader.load());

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
              Objects.requireNonNull(FxmlLoader.class.getResource("/css/components/field.css"))
                  .toExternalForm());

      scene.getStylesheets().addAll(stylesheets);

      stage.setMinWidth(1024);
      stage.setMinHeight(576);

      stage.setScene(scene);
      stage.show();

      return loader.getController();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static ResourceBundle bundle() {
    return ResourceBundle.getBundle("lang", Locale.getDefault());
  }
}
