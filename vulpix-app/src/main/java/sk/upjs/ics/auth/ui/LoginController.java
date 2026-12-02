package sk.upjs.ics.auth.ui;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ResourceBundle;
import javafx.concurrent.Task;
import javafx.fxml.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.AuthService;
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
  @FXML private Label errorLabel;
  @FXML private Button submitButton;
  @FXML private ProgressIndicator progress;
  @FXML private Hyperlink toggleModeLink;
  @FXML private ResourceBundle resources;

  @FXML
  private void onToggleMode() {
    registerMode = !registerMode;

    setVisibleManaged(usernameField, registerMode);

    if (registerMode) {
      submitButton.setText(resources.getString("login.register"));
      toggleModeLink.setText(resources.getString("login.toLogin"));
    } else {
      submitButton.setText(resources.getString("login.submit"));
      toggleModeLink.setText(resources.getString("login.toRegister"));
    }

    hideError();
  }

  @FXML
  private void onSubmit() {
    String email = emailField.getText().trim();
    String password = passwordField.getText();
    String username = usernameField.getText().trim();

    if (email.isEmpty() || password.isEmpty()) {
      showError("error.fieldsRequired");
      return;
    }

    if (registerMode && username.isEmpty()) {
      showError("error.fieldsRequired");
      return;
    }

    // Copy the field: the user may toggle the mode while the request is running
    boolean register = registerMode;
    String deviceInfo = deviceInfo();

    setBusy(true);

    // Network call must not run on the FX thread, otherwise the window freezes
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

    // onSucceeded / onFailed run back on the FX thread, so touching the UI is safe here
    task.setOnSucceeded(
        e -> {
          setBusy(false);
          router.toLibrary();
        });

    task.setOnFailed(
        e -> {
          setBusy(false);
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

  private void setBusy(boolean busy) {
    submitButton.setDisable(busy);
    setVisibleManaged(progress, busy);

    if (busy) {
      hideError();
    }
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
