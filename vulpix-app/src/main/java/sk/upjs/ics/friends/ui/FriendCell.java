package sk.upjs.ics.friends.ui;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.input.MouseButton;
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
  private final Consumer<UserDto> onProfile;

  public FriendCell(
      ResourceBundle resources,
      Consumer<UserDto> onProfile,
      Consumer<UserDto> onMessage,
      Consumer<UserDto> onRemove) {
    this.resources = resources;
    this.onRemove = onRemove;
    this.onMessage = onMessage;
    this.onProfile = onProfile;
    this.fmt =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault());
    setOnMouseClicked(
        e -> {
          if (e.getButton() != MouseButton.PRIMARY || isEmpty() || getItem() == null) return;
          if (isInsideButton(e.getPickResult().getIntersectedNode())) return;
          onProfile.accept(getItem());
        });
  }

  private static boolean isInsideButton(Node node) {
    for (Node n = node; n != null; n = n.getParent()) {
      if (n instanceof ButtonBase) return true;
    }
    return false;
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
    row.setCursor(Cursor.HAND);
    message.setCursor(Cursor.DEFAULT);
    remove.setCursor(Cursor.DEFAULT);
    setGraphic(row);
  }

  private String lastSeen(UserDto friend) {
    if (friend.lastSeenAt() == null) return resources.getString("friends.lastSeenNever");
    return String.format(resources.getString("friends.lastSeen"), fmt.format(friend.lastSeenAt()));
  }
}
