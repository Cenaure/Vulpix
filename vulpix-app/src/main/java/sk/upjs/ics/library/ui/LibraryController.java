package sk.upjs.ics.library.ui;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.*;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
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
import sk.upjs.ics.launcher.ApplicationLauncher;
import sk.upjs.ics.launcher.runners.RunnerSpecifications;
import sk.upjs.ics.library.dao.ApplicationDao;
import sk.upjs.ics.library.dao.ApplicationSpecificationsDao;
import sk.upjs.ics.util.Router;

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
  private final ApplicationLauncher appLauncher = new ApplicationLauncher();

  @FXML private ResourceBundle resources;
  @FXML private ListView<CollectionEntity> collectionsList;
  @FXML private Label userLabel;
  @FXML private TextField searchField;
  @FXML private FlowPane gamesPane;
  @FXML private Label emptyLabel;
  @FXML private VBox detailPane;
  @FXML private Label detailName;
  @FXML private Label detailPlayed;
  @FXML private Label detailAdded;
  @FXML private Button playButton;

  private CollectionEntity selectedCollection;
  private List<ApplicationEntity> currentApps = new ArrayList<>();
  private ApplicationEntity selectedApp;

  @FXML
  private void initialize() {
    UserProfileDto profile = sessionStore.requireUserProfile();

    userLabel.setText(profile.username());
    collectionsList.getItems().setAll(collectionDao.getAllByUser(profile.id()));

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
  private void onShowProfile() {
    router.toProfile();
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

    Task<Long> task =
        new Task<>() {
          @Override
          protected Long call() throws Exception {
            Instant start = Instant.now();
            appLauncher.runApplication(
                Path.of(s.applicationPath()),
                this::updateMessage,
                new RunnerSpecifications(s.protonVersion(), s.winePrefix()));
            return Duration.between(start, Instant.now()).toSeconds();
          }
        };
    playButton.setDisable(true);
    task.messageProperty().addListener((obs, o, msg) -> playButton.setText(msg));
    task.setOnSucceeded(
        e -> {
          resetPlayButton();
          applicationDao.save(withPlayedSeconds(app, app.playedSeconds() + task.getValue()));
          loadApplications(app.userId());
        });

    task.setOnFailed(
        e -> {
          resetPlayButton();
          new Alert(Alert.AlertType.ERROR, resources.getString("error.launchFailed")).showAndWait();
        });
    Thread t = new Thread(task, "game");
    t.setDaemon(true);
    t.start();
  }

  private void resetPlayButton() {
    playButton.setDisable(false);
    playButton.setText(resources.getString("main.play"));
  }

  private static ApplicationEntity withPlayedSeconds(ApplicationEntity appEn, long seconds) {
    return new ApplicationEntity(
        appEn.id(),
        appEn.userId(),
        appEn.name(),
        seconds,
        appEn.backgroundImg(),
        appEn.logoImg(),
        appEn.iconImg(),
        appEn.coverImg(),
        appEn.isPrivate(),
        appEn.addedAt());
  }

  @FXML
  private void onLogout() {
    authService.logout();
    router.toLogin();
  }

  @FXML
  private void onCloseDetail() {
    selectedApp = null;
    gamesPane.getChildren().forEach(n -> n.getStyleClass().remove("selected"));
    showDetail(null);
  }
}
