package sk.upjs.ics.util;

import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.concurrent.Task;

public final class FxTasks {
  private FxTasks() {}

  public static <T> void call(
      Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
    Task<T> task =
        new Task<>() {
          @Override
          protected T call() throws Exception {
            return work.call();
          }
        };
    task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
    task.setOnFailed(e -> onError.accept(task.getException()));

    Thread thread = new Thread(task, "fx-task");
    thread.setDaemon(true);
    thread.start();
  }

  public static void run(Runnable work, Runnable onSuccess, Consumer<Throwable> onError) {
    call(
        () -> {
          work.run();
          return null;
        },
        v -> onSuccess.run(),
        onError);
  }
}
