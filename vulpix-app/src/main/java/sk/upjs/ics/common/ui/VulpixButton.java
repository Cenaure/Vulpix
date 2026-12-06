package sk.upjs.ics.common.ui;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.util.Duration;
import sk.upjs.ics.util.fxml.FxmlLoader;

// https://www.youtube.com/watch?v=K2saJq1UKqo
// custom component
public class VulpixButton extends Button {
  private static final PseudoClass LOADING = PseudoClass.getPseudoClass("loading");

  @FXML private Label spinner;
  private RotateTransition spin;
  private final BooleanProperty loading = new SimpleBooleanProperty(this, "loading", false);

  public VulpixButton() {
    FxmlLoader.loadComponent("button.fxml", this);
    setupElements();
  }

  private void setupElements() {
    spin = new RotateTransition(Duration.seconds(0.8), spinner);
    spin.setByAngle(360);
    spin.setCycleCount(Animation.INDEFINITE);
    spin.setInterpolator(Interpolator.LINEAR);

    loading.addListener((obs, was, isLoading) -> apply(isLoading));
  }

  private void apply(boolean isLoading) {
    pseudoClassStateChanged(LOADING, isLoading);
    setDisable(isLoading);
    // the skin only re-lays out on contentDisplay changes, not on the graphic's managed/visible
    setContentDisplay(isLoading ? ContentDisplay.LEFT : ContentDisplay.TEXT_ONLY);
    if (isLoading) {
      spin.playFromStart();
    } else {
      spin.stop();
      spinner.setRotate(0);
    }
  }

  public boolean isLoading() {
    return loading.get();
  }

  public void setLoading(boolean value) {
    loading.set(value);
  }

  public BooleanProperty loadingProperty() {
    return loading;
  }
}
