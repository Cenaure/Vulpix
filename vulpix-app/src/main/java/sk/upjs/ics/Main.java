package sk.upjs.ics;

import javafx.application.Application;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import sk.upjs.ics.auth.AuthService;
import sk.upjs.ics.util.Router;

public class Main extends Application {
  private AnnotationConfigApplicationContext ctx;

  public static void main(String[] args) {
    launch(args);
  }

  @Override
  public void start(Stage stage) throws Exception {
    stage.setTitle("Vulpix");

    Font.loadFont(Main.class.getResourceAsStream("/fonts/Phosphor.ttf"), 10);
    Font.loadFont(Main.class.getResourceAsStream("/fonts/Phosphor-Bold.ttf"), 10);

    // Spring factory that creates all the components
    ctx = new AnnotationConfigApplicationContext();
    ctx.registerBean(Stage.class, () -> stage);
    ctx.scan("sk.upjs.ics");
    ctx.refresh();

    Router router = ctx.getBean(Router.class);
    if (ctx.getBean(AuthService.class).tryToLoadSession()) router.toLibrary();
    else router.toLogin();

    //    var appDao = new InMemoryApplicationDao();

    //    ApplicationDao applicationDao = daoFactory.INSTANCE.applicationDao();
    //    CollectionDao collectionDao = daoFactory.INSTANCE.collectionDao();
    //    ApplicationSpecificationsDao specificationsDao =
    //        daoFactory.INSTANCE.applicationSpecificationsDao();
    //
    //    AppContext ctx =
    //        new AppContext(
    //            primaryStage, new MockAuthService(), applicationDao, collectionDao,
    // specificationsDao);
    //    ctx.showLogin();
  }

  @Override
  public void stop() {
    ctx.close(); // JavaFX calls this when the last window closes
  }
}
