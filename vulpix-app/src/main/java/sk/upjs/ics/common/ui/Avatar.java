package sk.upjs.ics.common.ui;

import java.util.UUID;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import sk.upjs.ics.util.http.Http;

public class Avatar extends StackPane {

    public Avatar(String username, UUID avatarImg, double size) {
        Label letter = new Label(username == null || username.isEmpty() ? "?" : username.substring(0, 1).toUpperCase());
        letter.getStyleClass().add("avatar-letter-small");

        ImageView image = new ImageView();
        image.setFitWidth(size);
        image.setFitHeight(size);
        image.setClip(new Circle(size / 2, size / 2, size / 2));
        if (avatarImg != null) {
            image.setImage(new Image(Http.BASE_URL + "/media/" + avatarImg, true));
        }

        getChildren().addAll(letter, image);
        getStyleClass().add("avatar-small");
        setStyle("-fx-background-radius: " + size / 2 + ";");
        setMinSize(size, size);
        setMaxSize(size, size);
    }
}