package sk.upjs.ics.auth.ui;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

import javafx.concurrent.Task;
import javafx.fxml.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.AuthService;
import sk.upjs.ics.common.ui.VulpixButton;
import sk.upjs.ics.dto.auth.SignInDto;
import sk.upjs.ics.dto.auth.SignUpDto;
import sk.upjs.ics.util.Router;
import sk.upjs.ics.util.http.ApiErrorMessages;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class LoginController {
  private final AuthService authService;
  private final Router router;

  private boolean registerMode = false;

  @FXML private TextField usernameField, emailField;
  @FXML private PasswordField passwordField;
  @FXML private StackPane hero;
  @FXML private Label titleLabel, subtitleLabel;
  @FXML private Label errorLabel;
  @FXML private VulpixButton submitButton;
  @FXML private Hyperlink toggleModeLink;
  @FXML private ResourceBundle resources;

  @FXML
  private void initialize() {
    // CSS background images ignore -fx-background-radius, so round the corners with a clip
    Rectangle clip = new Rectangle();
    clip.setArcWidth(28);
    clip.setArcHeight(28);
    clip.widthProperty().bind(hero.widthProperty());
    clip.heightProperty().bind(hero.heightProperty());
    hero.setClip(clip);
  }

  @FXML
  private void onToggleMode() {
    registerMode = !registerMode;

    setVisibleManaged(usernameField, registerMode);

    if (registerMode) {
      titleLabel.setText(resources.getString("login.registerTitle"));
      subtitleLabel.setText(resources.getString("login.registerSubtitle"));
      submitButton.setText(resources.getString("login.register"));
      toggleModeLink.setText(resources.getString("login.toLogin"));
    } else {
      titleLabel.setText(resources.getString("login.welcome"));
      subtitleLabel.setText(resources.getString("login.subtitle"));
      submitButton.setText(resources.getString("login.submit"));
      toggleModeLink.setText(resources.getString("login.toRegister"));
    }

    hideError();
  }

  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

  @FXML
  private void onSubmit() {
    String email = emailField.getText().trim();
    String password = passwordField.getText();
    String username = usernameField.getText().trim();

    if (email.isEmpty() || password.isEmpty() || (registerMode && username.isEmpty())) {
      showError("error.fieldsRequired");
      return;
    }

    if (!EMAIL.matcher(email).matches()) {
      showError("error.INVALID_EMAIL");
      return;
    }

    // same limits as @Size(min = 8, max = 72) in SignInDto / SignUpDto
    if (password.length() < 8 || password.length() > 72) {
      showError("error.PASSWORD_LENGTH");
      return;
    }

    boolean register = registerMode;
    String deviceInfo = deviceInfo();

    submitButton.setLoading(true);

    Task<Void> task =
        new Task<>() {
          @Override
          protected Void call() {
            if (register) {
              authService.signUp(new SignUpDto(username, email, password, deviceInfo));
            } else {
              authService.signIn(new SignInDto(email, password, deviceInfo));
            }
            return null;
          }
        };

    task.setOnSucceeded(
        e -> {
          submitButton.setLoading(false);
          router.toLibrary();
        });

    task.setOnFailed(
        e -> {
          submitButton.setLoading(false);
          showMessage(ApiErrorMessages.message(task.getException(), resources));
        });

    Thread thread = new Thread(task, "auth");
    thread.setDaemon(true);
    thread.start();
  }

  private static String deviceInfo() {
    String host;
    try {
      host = InetAddress.getLocalHost().getHostName();
    } catch (UnknownHostException e) {
      host = "unknown-host";
    }
    return host + " (" + System.getProperty("os.name") + ")";
  }

  private void showError(String key) {
    showMessage(resources.getString(key));
  }

  private void showMessage(String message) {
    errorLabel.setText(message);
    setVisibleManaged(errorLabel, true);
  }

  private void hideError() {
    setVisibleManaged(errorLabel, false);
  }

  private static void setVisibleManaged(Node node, boolean value) {
    node.setVisible(value);
    node.setManaged(value);
  }
}
