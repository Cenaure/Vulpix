package sk.upjs.ics.profile.ui;

import static sk.upjs.ics.util.TimeFormatter.formatMinutes;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.collection.dao.CollectionDao;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.entities.ApplicationEntity;
import sk.upjs.ics.library.dao.ApplicationDao;
import sk.upjs.ics.util.Router;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class ProfileController {
  //  private final AppContext appContext;

  private final SessionStore sessionStore;
  private final ApplicationDao applicationDao;
  private final CollectionDao collectionDao;

  @FXML private ResourceBundle resources;
  @FXML private Label avatarLetter;
  @FXML private Label usernameLabel;
  @FXML private Label emailLabel;
  @FXML private Label memberSinceLabel;
  @FXML private Label lastLoginLabel;
  @FXML private Label gamesCountLabel;
  @FXML private Label playtimeLabel;
  @FXML private Label collectionsCountLabel;
  @FXML private ListView<ApplicationEntity> topGamesList;

  @FXML
  private void initialize() {
    UserProfileDto profile = sessionStore.requireUserProfile();

    /// TODO: avatars
    showProfileInfo(profile);

    List<ApplicationEntity> apps = applicationDao.getAllByUser(profile.id());
    showStatistics(profile, apps);
    showTopGames(apps);
  }

  public void showProfileInfo(UserProfileDto profile) {
    /// TODO: figure out avatar
    String name = profile.username();
    avatarLetter.setText(name == null || name.isBlank() ? "?" : name.substring(0, 1).toUpperCase());

    usernameLabel.setText(name);

    emailLabel.setText(profile.email());

    DateTimeFormatter fmt =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault());;
    String never = resources.getString("profile.never");

    memberSinceLabel.setText(profile.createdAt() == null ? never : fmt.format(profile.createdAt()));
    lastLoginLabel.setText(
        profile.lastLoginAt() == null ? never : fmt.format(profile.lastLoginAt()));
  }

  public void showStatistics(UserProfileDto profile, List<ApplicationEntity> apps) {
    int totalMinutes = apps.stream().mapToInt(ApplicationEntity::playedMinutes).sum();

    gamesCountLabel.setText(String.valueOf(apps.size()));
    playtimeLabel.setText(formatMinutes(resources.getString("time.hm"), totalMinutes));

    int collectionsCount = collectionDao.getAllByUser(profile.id()).size();

    collectionsCountLabel.setText(String.valueOf(collectionsCount));
  }

  public void showTopGames(List<ApplicationEntity> apps) {
    topGamesList.setPlaceholder(new Label(resources.getString("profile.noGames")));
    topGamesList.setCellFactory(
        lv ->
            new ListCell<>() {
              @Override
              protected void updateItem(ApplicationEntity app, boolean empty) {
                super.updateItem(app, empty);
                setText(
                    empty || app == null
                        ? null
                        : app.name()
                            + "  ·  "
                            + formatMinutes(resources.getString("time.hm"), app.playedMinutes()));
              }
            });
    topGamesList
        .getItems()
        .setAll(
            apps.stream()
                .filter(a -> a.playedMinutes() > 0)
                .sorted(Comparator.comparingInt(ApplicationEntity::playedMinutes).reversed())
                .limit(5)
                .toList());
  }

  @FXML
  private void onClose() {
    ((Stage) usernameLabel.getScene().getWindow()).close();
  }
}
