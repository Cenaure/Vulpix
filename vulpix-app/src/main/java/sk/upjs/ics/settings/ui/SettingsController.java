package sk.upjs.ics.settings.ui;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.UUID;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.AuthService;
import sk.upjs.ics.dto.auth.SessionDto;
import sk.upjs.ics.settings.AppSettings;
import sk.upjs.ics.settings.SettingsStore;
import sk.upjs.ics.util.Router;
import sk.upjs.ics.util.http.ApiErrorMessages;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class SettingsController {
  private static final Map<String, String> LANGUAGE_NAMES =
      Map.of("en", "English", "sk", "Slovenčina", "uk", "Українська", "ru", "Русский");

  private final SettingsStore settingsStore;
  private final AuthService authService;
  private final Router router;

  @FXML private ResourceBundle resources;
  @FXML private ComboBox<String> languageBox;
  @FXML private ComboBox<String> themeBox;
  @FXML private ListView<SessionDto> sessionsList;
  @FXML private Label errorLabel;

  @FXML
  private void initialize() {
    AppSettings current = settingsStore.get();

    languageBox.getItems().setAll(AppSettings.LANGUAGES);
    languageBox.setConverter(converter(LANGUAGE_NAMES::get));
    languageBox.setValue(current.language());
    themeBox.getItems().setAll(AppSettings.DARK, AppSettings.LIGHT);
    themeBox.setConverter(converter(t -> resources.getString("settings.theme." + t)));
    themeBox.setValue(settingsStore.isLight() ? AppSettings.LIGHT : AppSettings.DARK);
    loadSessions();
  }

  private void loadSessions() {
    UUID thisSession = authService.currentSessionId().orElse(null);
    DateTimeFormatter fmt =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault());

    sessionsList.setCellFactory(
        lv ->
            new ListCell<>() {
              @Override
              protected void updateItem(SessionDto s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                  setText(null);
                  return;
                }
                String text = s.deviceInfo() + " . " + fmt.format(s.createdAt());
                if (s.id().equals(thisSession)) {
                  text += " (" + resources.getString("settings.thisDevice") + ")";
                }
                setText(text);
              }
            });
    try {
      sessionsList.getItems().setAll(authService.mySessions());
    } catch (RuntimeException e) {
      showError(e);
    }
  }

  @FXML
  private void onSave() {
    settingsStore.save(new AppSettings(languageBox.getValue(), themeBox.getValue()));
    close();
    router.toLibrary();
  }

  @FXML
  private void onCancel() {
    close();
  }

  @FXML
  private void onRevokeAll() {
    Alert confirm =
        new Alert(
            Alert.AlertType.CONFIRMATION,
            resources.getString("settings.revokeAllConfirm"),
            ButtonType.OK,
            ButtonType.CANCEL);
    confirm.initOwner(sessionsList.getScene().getWindow());
    confirm.setHeaderText(null);
    if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

    try {
      authService.revokeAllSessions();
    } catch (RuntimeException e) {
    }
    close();
    router.toLogin();
  }

  private void showError(Throwable error) {
    errorLabel.setText(ApiErrorMessages.message(error, resources));
    errorLabel.setVisible(true);
    errorLabel.setManaged(true);
  }

  private void close() {
    ((Stage) languageBox.getScene().getWindow()).close();
  }

  private static StringConverter<String> converter(java.util.function.Function<String, String> f) {
    return new StringConverter<>() {
      @Override
      public String toString(String value) {
        return value == null ? "" : f.apply(value);
      }

      @Override
      public String fromString(String text) {
        return null;
      }
    };
  }
}
