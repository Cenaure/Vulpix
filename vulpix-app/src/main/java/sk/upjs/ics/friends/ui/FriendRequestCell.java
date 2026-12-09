package sk.upjs.ics.friends.ui;

import java.util.ResourceBundle;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import sk.upjs.ics.common.ui.Avatar;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;

public class FriendRequestCell extends ListCell<IncomingFriendshipDto> {
  private final ResourceBundle resources;
  private final Consumer<IncomingFriendshipDto> onAccept;
  private final Consumer<IncomingFriendshipDto> onDecline;

  public FriendRequestCell(
      ResourceBundle resources,
      Consumer<IncomingFriendshipDto> onAccept,
      Consumer<IncomingFriendshipDto> onDecline) {
    this.resources = resources;
    this.onAccept = onAccept;
    this.onDecline = onDecline;
  }

  @Override
  protected void updateItem(IncomingFriendshipDto request, boolean empty) {
    super.updateItem(request, empty);
    setText(null);
    if (empty || request == null) {
      setGraphic(null);
      return;
    }

    Label name = new Label(request.username());
    name.getStyleClass().add("user-name");

    Button accept = new Button(resources.getString("friends.accept"));
    accept.getStyleClass().add("small");
    accept.setOnAction(e -> onAccept.accept(request));

    Button decline = new Button(resources.getString("friends.decline"));
    decline.getStyleClass().addAll("secondary", "small");
    decline.setOnAction(e -> onDecline.accept(request));

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);

    HBox row =
        new HBox(
            10,
            new Avatar(request.username(), request.avatarImg(), 32),
            name,
            spacer,
            accept,
            decline);
    row.setAlignment(Pos.CENTER_LEFT);
    setGraphic(row);
  }
}
