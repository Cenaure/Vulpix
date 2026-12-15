package sk.upjs.ics.play.service;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javafx.beans.property.*;
import javafx.concurrent.Task;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Component;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.launcher.ApplicationLauncher;
import sk.upjs.ics.launcher.ApplicationSpecifications;
import sk.upjs.ics.launcher.runners.RunnerException;
import sk.upjs.ics.launcher.runners.RunnerExceptionCodes;
import sk.upjs.ics.launcher.runners.RunnerSpecifications;
import sk.upjs.ics.play.dao.PlaySessionDao;
import sk.upjs.ics.util.http.ApiException;

// Singleton, so the running game outlives the library screen
@Component
@RequiredArgsConstructor
public class PlaySessionService {
  private final PlaySessionDao playSessionDao;
  private final ApplicationLauncher appLauncher = new ApplicationLauncher();

  // Subscribable properties
  @Getter private final ObjectProperty<UUID> runningApp = new SimpleObjectProperty<>();
  @Getter private final StringProperty status = new SimpleStringProperty();

  // set by the library screen that is currently shown
  @Setter private Consumer<Throwable> onFinished;

  public boolean isRunning() {
    return runningApp.get() != null;
  }

  // must be called on the FX thread
  public void play(UUID appId, ApplicationSpecifications s) {
    if (isRunning()) return;

    Task<Void> task =
        new Task<>() {
          @Override
          protected Void call() {
            start(appId);

            ScheduledExecutorService pinger =
                Executors.newSingleThreadScheduledExecutor(
                    r -> {
                      Thread t = new Thread(r, "play-ping");
                      t.setDaemon(true);
                      return t;
                    });

            pinger.scheduleAtFixedRate(
                () -> {
                  try {
                    ping(appId);
                  } catch (RuntimeException e) {
                    System.out.println("Ping failed: " + e.getMessage());
                  }
                },
                60,
                60,
                TimeUnit.SECONDS);

            try {
              appLauncher.runApplication(
                  applicationPath(s),
                  this::updateMessage,
                  new RunnerSpecifications(s.protonVersion(), s.winePrefix(), s.launchOptions()));
            } finally {
              pinger.shutdownNow();
              finish(appId);
            }

            return null;
          }
        };

    runningApp.set(appId);
    status.bind(task.messageProperty());
    task.setOnSucceeded(e -> done(null));
    task.setOnFailed(e -> done(task.getException()));

    Thread t = new Thread(task, "game");
    t.setDaemon(true);
    t.start();
  }

  private static Path applicationPath(ApplicationSpecifications s) {
    try {
      return Path.of(s.applicationPath());
    } catch (NullPointerException | InvalidPathException e) {
      throw new RunnerException(
          RunnerExceptionCodes.APPLICATION_PATH_INVALID, e, s.applicationPath());
    }
  }

  private void done(Throwable error) {
    status.unbind();
    status.set(null);
    runningApp.set(null);
    if (onFinished != null) onFinished.accept(error);
  }

  public void start(UUID appID) {
    try {
      this.playSessionDao.start(appID);
    } catch (ApiException e) {
      if (e.getCode() != ApiExceptionCodes.PLAY_SESSION_ALREADY_STARTED) throw e;
      this.playSessionDao.finish(appID);
      this.playSessionDao.start(appID);
    }
  }

  public void ping(UUID appId) {
    this.playSessionDao.ping(appId);
  }

  public void finish(UUID appId) {
    this.playSessionDao.finish(appId);
  }
}
