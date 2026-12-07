package sk.upjs.ics.library.ui;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.AuthService;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.collection.dao.CollectionDao;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.entities.ApplicationEntity;
import sk.upjs.ics.entities.ApplicationSpecificationsEntity;
import sk.upjs.ics.entities.CollectionEntity;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.launcher.ApplicationLauncher;
import sk.upjs.ics.launcher.runners.RunnerSpecifications;
import sk.upjs.ics.library.dao.ApplicationDao;
import sk.upjs.ics.library.dao.ApplicationSpecificationsDao;
import sk.upjs.ics.play.dao.PlaySessionDao;
import sk.upjs.ics.util.Router;
import sk.upjs.ics.util.http.ApiErrorMessages;
import sk.upjs.ics.util.http.ApiException;
import sk.upjs.ics.util.http.Http;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class LibraryController {
  // Spring DI
  private final SessionStore sessionStore;
  private final Router router;
  private final CollectionDao collectionDao;
  private final ApplicationDao applicationDao;
  private final AuthService authService;
  private final ApplicationSpecificationsDao specificationsDao;
  private final PlaySessionDao playSessionDao;
  private final ApplicationLauncher appLauncher = new ApplicationLauncher();

  @FXML private ResourceBundle resources;
  @FXML private ListView<CollectionEntity> collectionsList;
  @FXML private TextField searchField;
  @FXML private FlowPane gamesPane;
  @FXML private Label emptyLabel;
  @FXML private VBox detailPane;
  @FXML private Label detailName;
  @FXML private Label detailPlayed;
  @FXML private Label detailAdded;
  @FXML private Button playButton;
  @FXML private Button deleteButton;

  // Profile dropdown
  @FXML private Label avatarLetter;
  @FXML private ImageView avatarImage;
  @FXML private Label userLabel;

  private CollectionEntity selectedCollection;
  private List<ApplicationEntity> currentApps = new ArrayList<>();
  private ApplicationEntity selectedApp;

  @FXML
  private void initialize() {
    UserProfileDto profile = sessionStore.requireUserProfile();

    setUpCollectionsList();
    reloadCollections();

    collectionsList
        .getSelectionModel()
        .selectedItemProperty()
        .addListener(
            (obs, oldVal, newVal) -> {
              if (newVal == null) return;
              selectedCollection = newVal;
              loadApplications(profile.id());
            });

    searchField.textProperty().addListener((obs, oldVal, newVal) -> refresh());

    loadApplications(profile.id());
    deleteButton.disableProperty().bind(playButton.disableProperty());

    setupProfileDropdown(profile);
  }

  private void setupProfileDropdown(UserProfileDto profile) {
    String name = profile.username();
    userLabel.setText(name);
    avatarLetter.setText(name.substring(0, 1).toUpperCase());

    if (profile.avatarImg() != null) {
      avatarImage.setImage(new Image(Http.BASE_URL + "/media/" + profile.avatarImg(), true));
    }
  }

  private void loadApplications(UUID userId) {
    if (selectedCollection == null) {
      currentApps = applicationDao.getAllByUser(userId);
    } else {
      currentApps = collectionDao.getApplications(selectedCollection.id());
    }
    refresh();
  }

  private void refresh() {
    String query = searchField.getText().trim().toLowerCase();

    gamesPane.getChildren().clear();
    boolean selectedVisible = false;

    for (ApplicationEntity app : currentApps) {
      if (!app.name().toLowerCase().contains(query)) {
        continue;
      }

      Node card = createCard(app);

      if (selectedApp != null && selectedApp.id().equals(app.id())) {
        card.getStyleClass().add("selected");
        selectedVisible = true;
      }

      gamesPane.getChildren().add(card);
    }

    if (!selectedVisible) {
      selectedApp = null;
    }

    showDetail(selectedApp);
    emptyLabel.setVisible(gamesPane.getChildren().isEmpty());
  }

  private Node createCard(ApplicationEntity app) {
    String initial = app.name().isBlank() ? "?" : app.name().substring(0, 1).toUpperCase();

    Label letter = new Label(initial);
    letter.getStyleClass().add("cover-letter");

    // TODO: check whether there is an actual cover or  placeholder is needed
    StackPane cover = new StackPane(letter);
    cover.getStyleClass().add("cover-placeholder");
    cover.setPrefSize(150, 200);
    cover.setMinSize(150, 200);

    Label name = new Label(app.name());
    name.setWrapText(true);
    name.setMaxWidth(150);

    Label played = new Label(formatPlayed(app.playedSeconds()));
    played.getStyleClass().add("muted");

    VBox card = new VBox(8, cover, name, played);
    card.getStyleClass().add("game-card");
    card.setPrefWidth(174);

    card.setOnMouseClicked(
        e -> {
          selectedApp = app;
          gamesPane.getChildren().forEach(node -> node.getStyleClass().remove("selected"));
          card.getStyleClass().add("selected");
          showDetail(app);
        });

    return card;
  }

  private void showDetail(ApplicationEntity app) {
    boolean visible = app != null;
    detailPane.setVisible(visible);
    detailPane.setManaged(visible);
    if (!visible) {
      return;
    }
    detailName.setText(app.name());
    detailPlayed.setText(formatPlayed(app.playedSeconds()));
    String addedDate =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(resources.getLocale())
            .format(app.addedAt());

    detailAdded.setText(resources.getString("main.added") + " " + addedDate);
  }

  // TODO: move to utils, you will use it in several other places
  private String formatPlayed(long seconds) {
    return String.format(resources.getString("main.played"), seconds / 3600, (seconds % 3600) / 60);
  }

  @FXML
  private void onShowAll() {
    UserProfileDto profile = sessionStore.requireUserProfile();

    selectedCollection = null;
    collectionsList.getSelectionModel().clearSelection();
    loadApplications(profile.id());
  }

  @FXML
  private void onAddGame() {
    // TODO
    // I call `requireUserProfile` to get a profile in each method
    // but maybe it better to use subscription ???
    UserProfileDto profile = sessionStore.requireUserProfile();
    router.openAddApplication(() -> loadApplications(profile.id()));
  }

  @FXML
  private void onShowSettings() {
    router.openSettings();
  }

  @FXML
  private void onShowProfile() {
    router.toProfile();
  }

  @FXML
  private void onLogout() {
    authService.logout();
    router.toLogin();
  }

  @FXML
  private void onPlay() {
    ApplicationEntity app = selectedApp;
    if (app == null) return;

    Optional<ApplicationSpecificationsEntity> specifications =
        specificationsDao.getByApplicationId(app.id());

    if (specifications.isEmpty()) {
      new Alert(Alert.AlertType.ERROR, resources.getString("error.noSpecifications")).showAndWait();
      return;
    }

    ApplicationSpecificationsEntity s = specifications.get();

    Task<Void> task =
        new Task<>() {
          @Override
          protected Void call() throws Exception {
            startSession(app.id());
            ScheduledExecutorService pinger =
                Executors.newSingleThreadScheduledExecutor(
                    r -> {
                      Thread t = new Thread(r, "play-ping");
                      t.setDaemon(true);
                      return t;
                    });
            pinger.scheduleAtFixedRate(
                () -> {
                  try {
                    playSessionDao.ping(app.id());
                  } catch (RuntimeException e) {
                    System.out.println("Ping failed" + e.getMessage());
                  }
                },
                60,
                60,
                TimeUnit.SECONDS);
            try {
              appLauncher.runApplication(
                  Path.of(s.applicationPath()),
                  this::updateMessage,
                  new RunnerSpecifications(s.protonVersion(), s.winePrefix()));
            } finally {
              pinger.shutdownNow();
              playSessionDao.finish(app.id());
            }
            return null;
          }
        };
    playButton.setDisable(true);
    task.messageProperty().addListener((obs, o, msg) -> playButton.setText(msg));
    task.setOnSucceeded(
        e -> {
          resetPlayButton();
          loadApplications(app.userId());
        });

    task.setOnFailed(
        e -> {
          resetPlayButton();
          loadApplications(app.userId());
          Throwable error = task.getException();
          String msg =
              error instanceof ApiException
                  ? ApiErrorMessages.message(error, resources)
                  : resources.getString("error.launchFailed");

          new Alert(Alert.AlertType.ERROR, msg).showAndWait();
        });
    Thread t = new Thread(task, "game");
    t.setDaemon(true);
    t.start();
  }

  private void startSession(UUID appID) {
    try {
      playSessionDao.start(appID);
    } catch (ApiException e) {
      if (e.getCode() != ApiExceptionCodes.PLAY_SESSION_ALREADY_STARTED) throw e;
      playSessionDao.finish(appID);
      playSessionDao.start(appID);
    }
  }

  private void resetPlayButton() {
    playButton.setDisable(false);
    playButton.setText(resources.getString("main.play"));
  }

  @FXML
  private void onCloseDetail() {
    selectedApp = null;
    gamesPane.getChildren().forEach(n -> n.getStyleClass().remove("selected"));
    showDetail(null);
  }

  @FXML
  private void onEditGame() {
    ApplicationEntity app = selectedApp;
    if (app == null) return;
    router.openEditApplication(app, () -> loadApplications(app.userId()));
  }

  @FXML
  private void onDeleteGame() {
    ApplicationEntity app = selectedApp;
    if (app == null) return;
    Alert confirm =
        new Alert(
            Alert.AlertType.CONFIRMATION,
            String.format(resources.getString("main.deleteGameConfirm"), app.name()),
            ButtonType.OK,
            ButtonType.CANCEL);
    confirm.initOwner(gamesPane.getScene().getWindow());
    confirm.setHeaderText(null);
    if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

    try {
      applicationDao.delete(app.id());
    } catch (RuntimeException e) {
      showError(e);
      return;
    }
    specificationsDao.delete(app.id());
    selectedApp = null;
    loadApplications(app.userId());
  }

  @FXML
  private void onNewCollection() {
    TextInputDialog dialog = new TextInputDialog();
    dialog.initOwner(collectionsList.getScene().getWindow());
    dialog.setTitle(resources.getString("main.newCollection"));
    dialog.setHeaderText(null);

    dialog.setContentText(resources.getString("main.collectionName"));
    dialog
        .showAndWait()
        .map(String::trim)
        .filter(name -> !name.isEmpty())
        .ifPresent(
            name -> {
              try {
                UserProfileDto profile = sessionStore.requireUserProfile();
                CollectionEntity created =
                    collectionDao.save(new CollectionEntity(null, profile.id(), name));
                reloadCollections();
                collectionsList.getSelectionModel().select(created);
              } catch (RuntimeException e) {
                showError(e);
              }
            });
  }

  private void setUpCollectionsList() {
    collectionsList.setCellFactory(
        lv -> {
          ListCell<CollectionEntity> cell =
              new ListCell<>() {
                @Override
                protected void updateItem(CollectionEntity item, boolean empty) {
                  super.updateItem(item, empty);
                  setText(empty || item == null ? null : item.name());
                }
              };
          MenuItem delete = new MenuItem(resources.getString("main.deleteCollection"));
          delete.setOnAction(e -> deleteCollection(cell.getItem()));
          ContextMenu menu = new ContextMenu(delete);

          cell.emptyProperty()
              .addListener((obs, wasEmpty, isEmpty) -> cell.setContextMenu(isEmpty ? null : menu));
          return cell;
        });
    collectionsList.setOnKeyPressed(
        e -> {
          CollectionEntity selected = collectionsList.getSelectionModel().getSelectedItem();
          if (e.getCode() == KeyCode.DELETE && selected != null) deleteCollection(selected);
        });
  }

  private void deleteCollection(CollectionEntity collection) {
    Alert confirm =
        new Alert(
            Alert.AlertType.CONFIRMATION,
            String.format(resources.getString("main.deleteCollectionConfirm"), collection.name()),
            ButtonType.OK,
            ButtonType.CANCEL);
    confirm.initOwner(collectionsList.getScene().getWindow());
    confirm.setHeaderText(null);
    if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
    try {
      collectionDao.delete(collection.id());
    } catch (RuntimeException e) {
      showError(e);
      return;
    }
    if (collection.equals(selectedCollection)) {
      selectedCollection = null;
      loadApplications(collection.userId());
    }
    reloadCollections();
  }

  private void showError(Throwable error) {
    new Alert(Alert.AlertType.ERROR, ApiErrorMessages.message(error, resources)).showAndWait();
  }

  private void reloadCollections() {
    UserProfileDto profile = sessionStore.requireUserProfile();
    collectionsList.getItems().setAll(collectionDao.getAllByUser(profile.id()));
    if (selectedCollection != null && collectionsList.getItems().contains(selectedCollection)) {
      collectionsList.getSelectionModel().select(selectedCollection);
    }
  }
}
