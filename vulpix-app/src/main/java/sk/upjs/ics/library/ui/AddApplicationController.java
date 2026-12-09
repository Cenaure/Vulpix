package sk.upjs.ics.library.ui;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.UUID;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.collection.dao.CollectionDao;
import sk.upjs.ics.common.ui.VulpixButton;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.application.CreateApplicationDto;
import sk.upjs.ics.dto.application.UpdateApplicationDto;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.dto.collection.CollectionDto;
import sk.upjs.ics.entities.ApplicationSpecificationsEntity;
import sk.upjs.ics.launcher.ApplicationLauncher;
import sk.upjs.ics.library.dao.ApplicationSpecificationsDao;
import sk.upjs.ics.library.service.ApplicationService;
import sk.upjs.ics.util.Os;
import sk.upjs.ics.util.http.ApiErrorMessages;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class AddApplicationController {
  @Setter private Runnable onSaved;
  private final CollectionDao collectionDao;
  private final SessionStore sessionStore;
  private final ApplicationService applicationService;
  private final ApplicationSpecificationsDao specificationDao;

  @FXML private ResourceBundle resources;
  @FXML private TextField nameField;
  @FXML private TextField pathField;
  @FXML private VBox protonBox;
  @FXML private TextField protonVersionField;
  @FXML private TextField winePrefixField;
  @FXML private TextField launchOptionsField;
  @FXML private ListView<CollectionDto> collectionsList;
  @FXML private CheckBox privateCheck;
  @FXML private Label errorLabel;
  @FXML private Label titleLabel;
  @FXML private VulpixButton saveButton;

  private ApplicationDto editing;

  @FXML
  private void initialize() {
    UserProfileDto profile = sessionStore.requireUserProfile();

    boolean visible = needsProton(pathField.getText());
    protonBox.setVisible(visible);
    protonBox.setManaged(visible);

    pathField
        .textProperty()
        .addListener(
            (obs, oldValue, newValue) -> {
              boolean show = needsProton(newValue);
              protonBox.setVisible(show);
              protonBox.setManaged(show);
            });

    collectionsList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    collectionsList.setCellFactory(
        lv ->
            new ListCell<>() {
              @Override
              protected void updateItem(CollectionDto item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.name());
              }
            });
    collectionsList.getItems().setAll(collectionDao.getAllByUser(profile.id()));
  }

  @FXML
  private void onBrowseExe() {
    FileChooser chooser = new FileChooser();
    chooser.setTitle(resources.getString("add.chooseExe"));
    File file = chooser.showOpenDialog(pathField.getScene().getWindow());
    if (file == null) {
      return;
    }

    pathField.setText(file.getAbsolutePath());
    if (nameField.getText().isBlank()) {
      String fileName = file.getName();
      int dot = fileName.lastIndexOf('.');
      nameField.setText(dot > 0 ? fileName.substring(0, dot) : fileName);
    }
  }

  @FXML
  private void onBrowsePrefix() {
    DirectoryChooser chooser = new DirectoryChooser();
    chooser.setTitle(resources.getString("add.choosePrefix"));
    File dir = chooser.showDialog(winePrefixField.getScene().getWindow());
    if (dir != null) {
      winePrefixField.setText(dir.getAbsolutePath());
    }
  }

  @FXML
  private void onSave() {
    String name = nameField.getText().trim();
    String path = pathField.getText().trim();

    if (name.isEmpty()) {
      showError("add.error.nameRequired");
      return;
    }
    if (path.isEmpty()) {
      showError("add.error.pathRequired");
      return;
    }
    if (!fileExists(path)) {
      showError("add.error.pathInvalid");
      return;
    }

    // read the form on the FX thread, the task only talks to the server
    boolean proton = needsProton(path);
    String protonVersion = proton ? emptyToNull(protonVersionField.getText()) : null;
    String winePrefix = proton ? emptyToNull(winePrefixField.getText()) : null;
    String launchOptions = emptyToNull(launchOptionsField.getText());
    boolean isPrivate = privateCheck.isSelected();
    ApplicationDto original = editing;
    List<CollectionDto> collections = new ArrayList<>(collectionsList.getItems());
    List<CollectionDto> selected =
        new ArrayList<>(collectionsList.getSelectionModel().getSelectedItems());

    errorLabel.setVisible(false);
    errorLabel.setManaged(false);
    saveButton.setLoading(true);

    Task<Void> task =
        new Task<>() {
          @Override
          protected Void call() {
            ApplicationDto saved =
                original == null
                    ? applicationService.create(
                        new CreateApplicationDto(name, protonVersion, launchOptions))
                    : applicationService.update(
                        original.id(),
                        new UpdateApplicationDto(name, protonVersion, launchOptions, isPrivate));

            specificationDao.save(
                new ApplicationSpecificationsEntity(
                    saved.id(), path, protonVersion, winePrefix, launchOptions));

            syncCollections(saved.id(), original != null, collections, selected);
            return null;
          }
        };

    task.setOnSucceeded(
        e -> {
          saveButton.setLoading(false);
          onSaved.run();
          close();
        });

    task.setOnFailed(
        e -> {
          saveButton.setLoading(false);
          errorLabel.setText(ApiErrorMessages.message(task.getException(), resources));
          errorLabel.setVisible(true);
          errorLabel.setManaged(true);
        });

    Thread thread = new Thread(task, "save-application");
    thread.setDaemon(true);
    thread.start();
  }

  // add to newly selected collections, remove from deselected ones
  private void syncCollections(
      UUID applicationId,
      boolean editing,
      List<CollectionDto> collections,
      List<CollectionDto> selected) {
    for (CollectionDto c : collections) {
      boolean wasIn = editing && isInCollection(c, applicationId);
      boolean isIn = selected.contains(c);
      if (isIn && !wasIn) collectionDao.addApplication(c.id(), applicationId);
      if (!isIn && wasIn) collectionDao.removeApplication(c.id(), applicationId);
    }
  }

  @FXML
  private void onCancel() {
    close();
  }

  // hope you're happy now
  private static boolean needsProton(String path) {
    if (Os.current() != Os.LINUX || !fileExists(path)) return false;
    try {
      return ApplicationLauncher.isWindowsExecutable(Path.of(path));
    } catch (RuntimeException e) {
      return false;
    }
  }

  private static boolean fileExists(String path) {
    try {
      return Files.isRegularFile(Path.of(path));
    } catch (InvalidPathException e) {
      return false;
    }
  }

  private static String emptyToNull(String text) {
    return text == null || text.isBlank() ? null : text.trim();
  }

  private void showError(String key) {
    errorLabel.setText(resources.getString(key));
    errorLabel.setVisible(true);
    errorLabel.setManaged(true);
  }

  private void close() {
    ((Stage) nameField.getScene().getWindow()).close();
  }

  public void edit(ApplicationDto app) {
    editing = app;
    titleLabel.setText(resources.getString("add.editTitle"));
    saveButton.setText(resources.getString("add.saveChanges"));

    nameField.setText(app.name());

    // only when editing, a new application gets the server default
    privateCheck.setVisible(true);
    privateCheck.setManaged(true);
    privateCheck.setSelected(Boolean.TRUE.equals(app.isPrivate()));

    specificationDao
        .getByApplicationId(app.id())
        .ifPresent(
            s -> {
              pathField.setText(s.applicationPath()); // listener shows/hides the Proton box
              protonVersionField.setText(Objects.requireNonNullElse(s.protonVersion(), ""));
              winePrefixField.setText(Objects.requireNonNullElse(s.winePrefix(), ""));
              launchOptionsField.setText(Objects.requireNonNullElse(s.launchOptions(), ""));
            });

    for (CollectionDto c : collectionsList.getItems()) {
      if (isInCollection(c, app.id())) collectionsList.getSelectionModel().select(c);
    }
  }

  private boolean isInCollection(CollectionDto collection, UUID applicationId) {
    return collectionDao.getApplications(collection.id()).stream()
        .anyMatch(a -> a.id().equals(applicationId));
  }
}
