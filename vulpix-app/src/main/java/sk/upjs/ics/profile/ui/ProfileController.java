package sk.upjs.ics.profile.ui;

import static sk.upjs.ics.util.TimeFormatter.formatSeconds;

import java.io.File;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.collection.dao.CollectionDao;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.library.service.ApplicationService;
import sk.upjs.ics.profile.service.UserService;
import sk.upjs.ics.util.Router;
import sk.upjs.ics.util.http.ApiErrorMessages;
import sk.upjs.ics.util.http.Http;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class ProfileController {

  private final SessionStore sessionStore;
  private final ApplicationService applicationService;
  private final CollectionDao collectionDao;
  private final Router router;
  private final UserService userService;

  @FXML private ResourceBundle resources;
  @FXML private Label avatarLetter;
  @FXML private Label usernameLabel;
  @FXML private Label emailLabel;
  @FXML private Label memberSinceLabel;
  @FXML private Label lastLoginLabel;
  @FXML private Label gamesCountLabel;
  @FXML private Label playtimeLabel;
  @FXML private Label collectionsCountLabel;
  @FXML private ListView<ApplicationDto> topGamesList;
  @FXML private ImageView avatarImage;
  @FXML private StackPane avatarPane;
  @FXML private Label avatarErrorLabel;

  @FXML
  private void initialize() {
    UserProfileDto profile = sessionStore.requireUserProfile();

    showProfileInfo(profile);

    List<ApplicationDto> apps = applicationService.getAllByUser(profile.id());
    showStatistics(profile, apps);
    showTopGames(apps);
  }

  public void showProfileInfo(UserProfileDto profile) {
    String name = profile.username();

    avatarLetter.setText(name.substring(0, 1).toUpperCase());
    if (profile.avatarImg() != null) {
      avatarImage.setImage(new Image(Http.BASE_URL + "/media/" + profile.avatarImg(), true));
    }

    usernameLabel.setText(name);

    emailLabel.setText(profile.email());

    DateTimeFormatter fmt =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault());
    ;
    String never = resources.getString("profile.never");

    memberSinceLabel.setText(profile.createdAt() == null ? never : fmt.format(profile.createdAt()));
    lastLoginLabel.setText(
        profile.lastLoginAt() == null ? never : fmt.format(profile.lastLoginAt()));
  }

  public void showStatistics(UserProfileDto profile, List<ApplicationDto> apps) {
    long totalSeconds = apps.stream().mapToLong(ApplicationDto::playedSeconds).sum();

    gamesCountLabel.setText(String.valueOf(apps.size()));
    playtimeLabel.setText(formatSeconds(resources.getString("time.hm"), totalSeconds));

    int collectionsCount = collectionDao.getAllByUser(profile.id()).size();

    collectionsCountLabel.setText(String.valueOf(collectionsCount));
  }

  public void showTopGames(List<ApplicationDto> apps) {
    topGamesList.setPlaceholder(new Label(resources.getString("profile.noGames")));
    topGamesList.setCellFactory(
        lv ->
            new ListCell<>() {
              @Override
              protected void updateItem(ApplicationDto app, boolean empty) {
                super.updateItem(app, empty);
                setText(
                    empty || app == null
                        ? null
                        : app.name()
                            + "  ·  "
                            + formatSeconds(resources.getString("time.hm"), app.playedSeconds()));
              }
            });
    topGamesList
        .getItems()
        .setAll(
            apps.stream()
                .filter(a -> a.playedSeconds() > 0)
                .sorted(Comparator.comparingLong(ApplicationDto::playedSeconds).reversed())
                .limit(5)
                .toList());
  }

  @FXML
  private void onChangeAvatar() {
    FileChooser chooser = new FileChooser();
    chooser.setTitle(resources.getString("profile.chooseAvatar"));
    // JavaFX can't render webp/ico, so only offer what the profile can show
    chooser
        .getExtensionFilters()
        .add(
            new FileChooser.ExtensionFilter(
                resources.getString("profile.images"), "*.png", "*.jpg", "*.jpeg"));
    File file = chooser.showOpenDialog(avatarPane.getScene().getWindow());
    if (file == null) {
      return;
    }

    avatarErrorLabel.setVisible(false);
    avatarErrorLabel.setManaged(false);
    avatarPane.setDisable(true);

    Task<UserProfileDto> task =
        new Task<>() {
          @Override
          protected UserProfileDto call() {
            return userService.updateAvatar(file.toPath());
          }
        };

    task.setOnSucceeded(
        e -> {
          avatarPane.setDisable(false);
          showProfileInfo(task.getValue());
        });

    task.setOnFailed(
        e -> {
          avatarPane.setDisable(false);
          avatarErrorLabel.setText(ApiErrorMessages.message(task.getException(), resources));
          avatarErrorLabel.setVisible(true);
          avatarErrorLabel.setManaged(true);
        });

    Thread thread = new Thread(task, "avatar-upload");
    thread.setDaemon(true);
    thread.start();
  }

  @FXML
  private void onClose() {
    router.toLibrary();
  }
}
