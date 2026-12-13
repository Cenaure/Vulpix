package sk.upjs.ics.profile.ui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ResourceBundle;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.common.ui.Avatar;
import sk.upjs.ics.dto.application.ApplicationDto;
import sk.upjs.ics.dto.play_sessions.RecentActivityDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.profile.service.FriendProfileService;
import sk.upjs.ics.profile.service.FriendProfileService.FriendProfile;
import sk.upjs.ics.util.FxTasks;
import sk.upjs.ics.util.Router;
import sk.upjs.ics.util.TimeFormatter;
import sk.upjs.ics.util.http.ApiErrorMessages;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class FriendProfileController {
  private final FriendProfileService friendProfileService;
  private final Router router;

  @FXML private ResourceBundle resources;
  @FXML private StackPane avatarBox;
  @FXML private Label usernameLabel;
  @FXML private Label lastSeenLabel;
  @FXML private Label playingNowLabel;
  @FXML private Label gamesCountLabel;
  @FXML private Label playtimeLabel;
  @FXML private Label recentPlaytimeLabel;
  @FXML private Label errorLabel;
  @FXML private TextField filterField;
  @FXML private TableView<ApplicationDto> gamesTable;
  @FXML private TableColumn<ApplicationDto, String> nameColumn;
  @FXML private TableColumn<ApplicationDto, Long> playtimeColumn;
  @FXML private TableColumn<ApplicationDto, Instant> addedColumn;
  @FXML private ListView<RecentActivityDto> recentList;

  private final ObservableList<ApplicationDto> games = FXCollections.observableArrayList();
  private DateTimeFormatter dateFmt;
  private DateTimeFormatter dateTimeFmt;
  private UserDto friend;

  @FXML
  private void initialize() {
    dateFmt =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault());
    dateTimeFmt =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault());

    setUpGamesTable();
    setUpRecentList();
  }

  private void setUpGamesTable() {
    nameColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().name()));

    playtimeColumn.setCellValueFactory(
        c -> new ReadOnlyObjectWrapper<>(c.getValue().playedSeconds()));

    playtimeColumn.setCellFactory(
        col ->
            new TableCell<>() {
              @Override
              protected void updateItem(Long seconds, boolean empty) {
                super.updateItem(seconds, empty);
                setText(empty ? null : formatTime(seconds));
              }
            });
    addedColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().addedAt()));
    addedColumn.setCellFactory(
        col ->
            new TableCell<>() {
              @Override
              protected void updateItem(Instant added, boolean empty) {
                super.updateItem(added, empty);
                setText(empty || added == null ? null : dateFmt.format(added));
              }
            });

    FilteredList<ApplicationDto> filtered = new FilteredList<>(games);
    filterField
        .textProperty()
        .addListener(
            (obs, old, query) ->
                filtered.setPredicate(g -> FriendProfileService.matches(g, query)));
    SortedList<ApplicationDto> sorted = new SortedList<>(filtered);
    sorted.comparatorProperty().bind(gamesTable.comparatorProperty());

    gamesTable.setItems(sorted);
    gamesTable.setPlaceholder(new Label(resources.getString("friendProfile.noGames")));
    gamesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    playtimeColumn.setSortType(TableColumn.SortType.DESCENDING);
    gamesTable.getSortOrder().add(playtimeColumn);
  }

  private void setUpRecentList() {
    recentList.setPlaceholder(new Label(resources.getString("friendProfile.noRecent")));
    recentList.setCellFactory(
        lv ->
            new ListCell<>() {
              @Override
              protected void updateItem(RecentActivityDto recent, boolean empty) {
                super.updateItem(recent, empty);
                setText(
                    empty || recent == null
                        ? null
                        : String.format(
                            resources.getString("friendProfile.recentItem"),
                            recent.name(),
                            formatTime(recent.recentSeconds()),
                            dateFmt.format(recent.lastPlayedAt())));
              }
            });
  }

  public void open(UserDto friend) {
    this.friend = friend;
    avatarBox.getChildren().setAll(new Avatar(friend.username(), friend.avatarImg(), 64));
    usernameLabel.setText(friend.username());
    lastSeenLabel.setText(
        friend.lastSeenAt() == null
            ? resources.getString("friends.lastSeenNever")
            : String.format(
                resources.getString("friends.lastSeen"), dateTimeFmt.format(friend.lastSeenAt())));
    FxTasks.call(() -> friendProfileService.load(friend.id()), this::show, this::showError);
  }

  private void show(FriendProfile profile) {
    games.setAll(profile.games());
    recentList.getItems().setAll(profile.recentActivities());

    gamesCountLabel.setText(String.valueOf(profile.games().size()));
    playtimeLabel.setText(formatTime(profile.totalSeconds()));
    recentPlaytimeLabel.setText(formatTime(profile.recentSeconds()));

    profile
        .playingNow()
        .ifPresentOrElse(
            now -> {
              playingNowLabel.setText(
                  String.format(resources.getString("friendProfile.playingNow"), now.name()));
              setShown(playingNowLabel, true);
            },
            () -> setShown(playingNowLabel, false));
  }

  @FXML
  private void onMessage() {
    router.openChat(friend);
  }

  @FXML
  private void onClose() {
    gamesTable.getScene().getWindow().hide();
  }

  private String formatTime(Long seconds) {
    return TimeFormatter.formatSeconds(
        resources.getString("time.hm"), seconds == null ? 0 : seconds);
  }

  private void showError(Throwable error) {
    errorLabel.setText(ApiErrorMessages.message(error, resources));
    setShown(errorLabel, true);
  }

  private static void setShown(Node node, boolean shown) {
    node.setVisible(shown);
    node.setManaged(shown);
  }
}
