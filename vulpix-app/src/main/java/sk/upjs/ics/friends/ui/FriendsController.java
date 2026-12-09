package sk.upjs.ics.friends.ui;

import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.friendship.IncomingFriendshipDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.friends.service.FriendshipService;
import sk.upjs.ics.util.FxTasks;
import sk.upjs.ics.util.Router;
import sk.upjs.ics.util.http.ApiErrorMessages;

@Component
@Scope("prototype")
@RequiredArgsConstructor
public class FriendsController {
    private final FriendshipService friendshipService;
    private final Router router;

    @FXML private ResourceBundle resources;
    @FXML private TextField filterField;
    @FXML private ListView<UserDto> friendsList;
    @FXML private Label friendsCountLabel;
    @FXML private TextField usernameField;
    @FXML private Button sendButton;
    @FXML private Label sentLabel;
    @FXML private ListView<IncomingFriendshipDto> incomingList;
    @FXML private Label incomingCountLabel;
    @FXML private Label errorLabel;

    private final ObservableList<UserDto> friends = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        FilteredList<UserDto> filtered = new FilteredList<>(friends);
        filterField
                .textProperty()
                .addListener((obs, old, q) -> filtered.setPredicate(f -> FriendshipService.matches(f, q)));

        friendsList.setItems(filtered);
        friendsList.setPlaceholder(new Label(resources.getString("friends.empty")));
        friendsList.setCellFactory(lv -> new FriendCell(resources, this::onRemove));

        incomingList.setPlaceholder(new Label(resources.getString("friends.noRequests")));
        incomingList.setCellFactory(lv -> new FriendRequestCell(resources, this::onAccept, this::onDecline));

        reloadFriends();
        reloadIncoming();
    }

    private void reloadFriends() {
        FxTasks.call(
                friendshipService::getFriends,
                list -> {
                    friends.setAll(list);
                    friendsCountLabel.setText("(" + list.size() + ")");
                },
                this::showError);
    }

    private void reloadIncoming() {
        FxTasks.call(
                friendshipService::getIncomingFrienRequests,
                list -> {
                    incomingList.getItems().setAll(list);
                    incomingCountLabel.setText("(" + list.size() + ")");
                },
                this::showError);
    }


    @FXML
    private void onSendRequest() {
        clearMessages();
        String username = usernameField.getText();
        if (username == null || username.isBlank()) {
            showMessage(errorLabel, resources.getString("error.fieldsRequired"));
            return;
        }

        sendButton.setDisable(true);
        FxTasks.call(
                () -> friendshipService.sendRequest(username),
                user -> {
                    sendButton.setDisable(false);
                    usernameField.clear();
                    showMessage(sentLabel, String.format(resources.getString("friends.requestSent"), user.username()));
                },
                error -> {
                    sendButton.setDisable(false);
                    showError(error);
                });
    }

    private void onAccept(IncomingFriendshipDto request) {
        clearMessages();
        FxTasks.run(
                () -> friendshipService.accept(request),
                () -> {
                    reloadIncoming();
                    reloadFriends();
                },
                this::showError);
    }

    private void onDecline(IncomingFriendshipDto request) {
        clearMessages();
        FxTasks.run(() -> friendshipService.decline(request), this::reloadIncoming, this::showError);
    }

    private void onRemove(UserDto friend) {
        if (!confirm(String.format(resources.getString("friends.removeConfirm"), friend.username()))) return;

        clearMessages();
        FxTasks.run(() -> friendshipService.remove(friend), this::reloadFriends, this::showError);
    }

    @FXML
    private void onBack() {
        router.toLibrary();
    }

    private boolean confirm(String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(friendsList.getScene().getWindow());
        alert.setHeaderText(null);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void showError(Throwable error) {
        showMessage(errorLabel, ApiErrorMessages.message(error, resources));
    }

    private void clearMessages() {
        setShown(errorLabel, false);
        setShown(sentLabel, false);
    }

    private static void showMessage(Label label, String text) {
        label.setText(text);
        setShown(label, true);
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

}