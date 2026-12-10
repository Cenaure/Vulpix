package sk.upjs.ics.chat.ui;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.UUID;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.chat.service.ChatService;
import sk.upjs.ics.common.ui.Avatar;
import sk.upjs.ics.dto.chat.MessageDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.util.FxTasks;
import sk.upjs.ics.util.Router;
import sk.upjs.ics.util.http.ApiErrorMessages;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class ChatController {
  private static final Duration POLL_INTERVAL = Duration.seconds(3);

  private final ChatService chatService;
  private final Router router;
  private final Stage stage;

  @FXML private ResourceBundle resources;
  @FXML private HBox friendHeader;
  @FXML private Button olderButton;
  @FXML private ListView<MessageDto> messagesList;
  @FXML private TextField inputField;
  @FXML private Button sendButton;
  @FXML private Label errorLabel;

  private final ObservableList<MessageDto> messages = FXCollections.observableArrayList();
  private final Set<UUID> knownIds = new HashSet<>();
  private final Timeline poller = new Timeline(new KeyFrame(POLL_INTERVAL, e -> poll()));

  private final ChangeListener<Scene> sceneListener =
      (obs, old, now) -> {
        if (now != messagesList.getScene()) stop();
      };

  private UserDto friend;
  private boolean polling;
  private boolean sending;

  @FXML
  private void initialize() {
    messagesList.setItems(messages);
    messagesList.setPlaceholder(new Label(resources.getString("chat.empty")));
    messagesList.setCellFactory(lv -> new MessageCell(resources, chatService::isMine, lv));

    inputField.textProperty().addListener((obs, old, text) -> updateSendButton());
    updateSendButton();

    poller.setCycleCount(Animation.INDEFINITE);
  }

  public void open(UserDto friend) {
    this.friend = friend;

    Label name = new Label(friend.username());
    name.getStyleClass().add("title");
    friendHeader.getChildren().setAll(new Avatar(friend.username(), friend.avatarImg(), 32), name);

    FxTasks.call(
        () -> chatService.getLatestMessages(friend),
        page -> {
          add(page);
          setShown(olderButton, page.size() == ChatService.PAGE_SIZE);
          scrollToBottom();
          markRead();
        },
        this::showError);

    stage.sceneProperty().addListener(sceneListener);
    poller.play();
  }

  private void poll() {
    if (polling) return;
    polling = true;

    FxTasks.call(
        () -> chatService.getLatestMessages(friend),
        page -> {
          polling = false;
          setShown(errorLabel, false);

          List<MessageDto> fresh = page.stream().filter(m -> !knownIds.contains(m.id())).toList();
          if (fresh.isEmpty()) return;

          add(fresh);
          scrollToBottom();
          if (fresh.stream().anyMatch(m -> !chatService.isMine(m))) markRead();
        },
        error -> {
          polling = false;
          showError(error);
        });
  }

  @FXML
  private void onLoadOlder() {
    if (messages.isEmpty()) return;

    MessageDto oldest = messages.get(0);
    olderButton.setDisable(true);
    FxTasks.call(
        () -> chatService.getOlderMessages(friend, oldest),
        page -> {
          olderButton.setDisable(false);
          add(page);
          setShown(olderButton, page.size() == ChatService.PAGE_SIZE);
          messagesList.scrollTo(page.size());
        },
        error -> {
          olderButton.setDisable(false);
          showError(error);
        });
  }

  private void add(List<MessageDto> page) {
    for (MessageDto message : page) {
      if (knownIds.add(message.id())) messages.add(message);
    }
    FXCollections.sort(messages, Comparator.comparing(MessageDto::sentAt));
  }

  private void markRead() {
    FxTasks.run(() -> chatService.markRead(friend), () -> {}, this::showError);
  }

  @FXML
  private void onSend() {
    String text = inputField.getText();
    if (sending || !ChatService.canSend(text)) return;

    sending = true;
    updateSendButton();
    FxTasks.call(
        () -> chatService.send(friend, text),
        message -> {
          sending = false;
          inputField.clear();
          add(List.of(message));
          scrollToBottom();
        },
        error -> {
          sending = false;
          updateSendButton();
          showError(error);
        });
  }

  private void updateSendButton() {
    sendButton.setDisable(sending || !ChatService.canSend(inputField.getText()));
  }

  @FXML
  private void onBack() {
    stop();
    router.toFriends();
  }

  private void stop() {
    poller.stop();
    stage.sceneProperty().removeListener(sceneListener);
  }

  private void scrollToBottom() {
    if (!messages.isEmpty()) messagesList.scrollTo(messages.size() - 1);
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
