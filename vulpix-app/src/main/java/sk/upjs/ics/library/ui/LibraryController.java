package sk.upjs.ics.library.ui;

import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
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
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.AuthService;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.collection.dao.CollectionDao;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.dto.collection.CollectionDto;
import sk.upjs.ics.entities.ApplicationSpecificationsEntity;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.launcher.ApplicationLauncher;
import sk.upjs.ics.launcher.runners.RunnerSpecifications;
import sk.upjs.ics.library.dao.ApplicationSpecificationsDao;
import sk.upjs.ics.library.service.ApplicationService;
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
  private final ApplicationService applicationService;
  private final AuthService authService;
  private final ApplicationSpecificationsDao specificationsDao;
  private final PlaySessionDao playSessionDao;
  private final ApplicationLauncher appLauncher = new ApplicationLauncher();

  @FXML private ResourceBundle resources;
  @FXML private ListView<CollectionDto> collectionsList;
  @FXML private TextField searchField;
  @FXML private FlowPane gamesPane;
  @FXML private Label emptyLabel;
  @FXML private VBox detailPane;
  @FXML private StackPane detailHero;
  @FXML private ImageView detailBackground;
  @FXML private ImageView detailIcon;
  @FXML private Label detailName;
  @FXML private Label detailPlayed;
  @FXML private Label detailAdded;
  @FXML private Button playButton;
  @FXML private Button deleteButton;

  // Profile dropdown
  @FXML private Label avatarLetter;
  @FXML private ImageView avatarImage;
  @FXML private Label userLabel;

  private CollectionDto selectedCollection;
  private List<ApplicationDto> currentApps = new ArrayList<>();
  private ApplicationDto selectedApp;

  @FXML
  private void initialize() {
    UserProfileDto profile = sessionStore.requireUserProfile();

    setUpCollectionsList();
    setUpDetailHero();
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
      currentApps = applicationService.getAllByUser(userId);
    } else {
      currentApps = collectionDao.getApplications(selectedCollection.id());
    }
    refresh();
  }

  private void refresh() {
    String query = searchField.getText().trim().toLowerCase();

    gamesPane.getChildren().clear();
    boolean selectedVisible = false;

    for (ApplicationDto app : currentApps) {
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

  private Node createCard(ApplicationDto app) {
    String initial = app.name().isBlank() ? "?" : app.name().substring(0, 1).toUpperCase();

    Label letter = new Label(initial);
    letter.getStyleClass().add("cover-letter");

    Label name = new Label(app.name());
    name.setWrapText(true);
    name.setMaxWidth(150);

    Label played = new Label(formatPlayed(app.playedSeconds()));
    played.getStyleClass().add("muted");

    VBox hoverData = new VBox(name, played);
    hoverData.alignmentProperty().setValue(Pos.BOTTOM_LEFT);
    hoverData.getStyleClass().add("card-hover-data");
    hoverData.visibleProperty().setValue(false);

    ImageView coverImage = new ImageView();
    if (app.coverImg() != null) {
      coverImage.setImage(new Image(Http.BASE_URL + "/media/" + app.coverImg(), true));
      coverImage.setFitWidth(150);
      coverImage.setFitHeight(200);
    }

    // TODO: check whether there is an actual cover or  placeholder is needed
    StackPane cover = new StackPane(letter, coverImage, hoverData);
    cover.getStyleClass().add("cover-placeholder");
    cover.getStyleClass().add("game-card");
    cover.setPrefSize(150, 200);
    cover.setMinSize(150, 200);

    cover.setOnMouseClicked(
        e -> {
          selectedApp = app;
          gamesPane.getChildren().forEach(node -> node.getStyleClass().remove("selected"));
          cover.getStyleClass().add("selected");
          showDetail(app);
        });

    cover.setOnMouseEntered(
        e -> {
          hoverData.visibleProperty().setValue(true);
        });

    cover.setOnMouseExited(
        e -> {
          hoverData.visibleProperty().setValue(false);
        });

    return cover;
  }

  private void showDetail(ApplicationDto app) {
    boolean visible = app != null;
    detailPane.setVisible(visible);
    detailPane.setManaged(visible);
    if (!visible) {
      return;
    }
    detailBackground.setImage(mediaImage(app.backgroundImage()));
    detailIcon.setImage(mediaImage(app.iconImg()));
    detailName.setText(app.name());
    detailPlayed.setText(formatPlayed(app.playedSeconds()));
    String addedDate =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault())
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
    ApplicationDto app = selectedApp;
    if (app == null) return;

    Optional<ApplicationSpecificationsEntity> specifications =
        specificationsDao.getByApplicationId(app.id());

    if (specifications.isEmpty()) {
      new Alert(Alert.AlertType.ERROR, resources.getString("error.noSpecifications")).showAndWait();
      return;
    }

    Task<Void> task = getTask(specifications, app);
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

  @NonNull private Task<Void> getTask(
      Optional<ApplicationSpecificationsEntity> specifications, ApplicationDto app) {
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
    return task;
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
    ApplicationDto app = selectedApp;
    if (app == null) return;
    router.openEditApplication(app, () -> loadApplications(app.userId()));
  }

  @FXML
  private void onDeleteGame() {
    ApplicationDto app = selectedApp;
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
      applicationService.delete(app.id());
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
                CollectionDto created =
                    collectionDao.save(new CollectionDto(null, profile.id(), name));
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
          ListCell<CollectionDto> cell =
              new ListCell<>() {
                @Override
                protected void updateItem(CollectionDto item, boolean empty) {
                  super.updateItem(item, empty);
                  setText(empty || item == null ? null : item.name());
                }
              };
          Label trashIcon = new Label("");
          trashIcon.getStyleClass().add("ph-icon");
          MenuItem delete = new MenuItem(resources.getString("main.deleteCollection"), trashIcon);
          delete.getStyleClass().add("danger");
          delete.setOnAction(e -> deleteCollection(cell.getItem()));
          ContextMenu menu = new ContextMenu(delete);

          cell.emptyProperty()
              .addListener((obs, wasEmpty, isEmpty) -> cell.setContextMenu(isEmpty ? null : menu));
          return cell;
        });
    collectionsList.setOnKeyPressed(
        e -> {
          CollectionDto selected = collectionsList.getSelectionModel().getSelectedItem();
          if (e.getCode() == KeyCode.DELETE && selected != null) deleteCollection(selected);
        });
  }

  private void deleteCollection(CollectionDto collection) {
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
