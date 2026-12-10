package sk.upjs.ics.chat.ui;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ResourceBundle;
import java.util.function.Predicate;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import sk.upjs.ics.dto.chat.MessageDto;

public class MessageCell extends ListCell<MessageDto> {
  private final Predicate<MessageDto> isMine;
  private final ListView<MessageDto> list;
  private final DateTimeFormatter fmt;

  public MessageCell(
      ResourceBundle resources, Predicate<MessageDto> isMine, ListView<MessageDto> list) {
    this.isMine = isMine;
    this.list = list;
    this.fmt =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(resources.getLocale())
            .withZone(ZoneId.systemDefault());
    setPrefWidth(0);
  }

  @Override
  protected void updateItem(MessageDto message, boolean empty) {
    super.updateItem(message, empty);
    setText(null);
    if (empty || message == null) {
      setGraphic(null);
      return;
    }

    boolean mine = isMine.test(message);

    Label bubble = new Label(message.content());
    bubble.getStyleClass().add("message-bubble");
    if (mine) bubble.getStyleClass().add("mine");
    bubble.setWrapText(true);
    bubble.setMinHeight(Region.USE_PREF_SIZE);
    bubble.maxWidthProperty().bind(list.widthProperty().multiply(0.65));

    Label time = new Label(fmt.format(message.sentAt()));
    time.getStyleClass().add("muted");

    Pos side = mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT;
    VBox box = new VBox(2, bubble, time);
    box.setAlignment(side);
    HBox row = new HBox(box);
    row.setAlignment(side);
    setGraphic(row);
  }
}
