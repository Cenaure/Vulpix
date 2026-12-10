package sk.upjs.ics.friends.ui;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import sk.upjs.ics.common.ui.Avatar;
import sk.upjs.ics.dto.user.UserDto;

public class FriendCell extends ListCell<UserDto> {
  private final ResourceBundle resources;
  private final Consumer<UserDto> onRemove;
  private final DateTimeFormatter fmt;
  private final Consumer<UserDto> onMessage;

  public FriendCell(
      ResourceBundle resources, Consumer<UserDto> onMessage, Consumer<UserDto> onRemove) {
    this.resources = resources;
    this.onRemove = onRemove;
    this.onMessage = onMessage;
    this.fmt =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault());
  }

  @Override
  protected void updateItem(UserDto friend, boolean empty) {
    super.updateItem(friend, empty);
    setText(null);
    if (empty || friend == null) {
      setGraphic(null);
      return;
    }

    Label name = new Label(friend.username());
    name.getStyleClass().add("user-name");
    Label lastSeen = new Label(lastSeen(friend));
    lastSeen.getStyleClass().add("muted");

    Button message = new Button(resources.getString("friends.message"));
    message.getStyleClass().add("small");
    message.setOnAction(e -> onMessage.accept(friend));

    Button remove = new Button(resources.getString("friends.remove"));
    remove.getStyleClass().addAll("danger", "small");
    remove.setOnAction(e -> onRemove.accept(friend));

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);

    HBox row =
        new HBox(
            10,
            new Avatar(friend.username(), friend.avatarImg(), 32),
            new VBox(2, name, lastSeen),
            spacer,
            message,
            remove);
    row.setAlignment(Pos.CENTER_LEFT);
    setGraphic(row);
  }

  private String lastSeen(UserDto friend) {
    if (friend.lastSeenAt() == null) return resources.getString("friends.lastSeenNever");
    return String.format(resources.getString("friends.lastSeen"), fmt.format(friend.lastSeenAt()));
  }
}
