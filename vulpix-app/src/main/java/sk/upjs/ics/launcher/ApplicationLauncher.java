package sk.upjs.ics.launcher;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import sk.upjs.ics.launcher.runners.*;
import sk.upjs.ics.util.Os;

public class ApplicationLauncher {

  public static IApplicationRunner retrieveRunner(
      Path forApplication, RunnerSpecifications specifications) {
    if (Os.current() == Os.OTHER) throw new RunnerException(RunnerExceptionCodes.UNSUPPORTED_OS);

    RunnerKind kind =
        Os.current() == Os.LINUX
            ? isWindowsExecutable(forApplication)
                ? RunnerKind.LINUX_PROTON
                : RunnerKind.LINUX_NATIVE
            : RunnerKind.WINDOWS_NATIVE;

    return switch (kind) {
      case RunnerKind.LINUX_NATIVE -> new LinuxNativeApplicationRunner(specifications);
      case RunnerKind.LINUX_PROTON -> new LinuxProtonApplicationRunner(specifications);
      case RunnerKind.WINDOWS_NATIVE -> new WindowsApplicationRunner(specifications);
    };
  }

  public void runApplication(
      Path applicationPath, Consumer<String> stageConsumer, RunnerSpecifications specifications)
      throws RunnerException {
    if (!Files.isRegularFile(applicationPath))
      throw new RunnerException(RunnerExceptionCodes.APPLICATION_PATH_INVALID, applicationPath);

    IApplicationRunner runner = retrieveRunner(applicationPath, specifications);

    try {
      System.out.println("RunnerKind=" + runner.kind());
      runner.run(applicationPath, line -> getCurrentStage(line, stageConsumer));
    } catch (IOException e) {
      throw new RunnerException(
          RunnerExceptionCodes.APPLICATION_LAUNCH_FAILED, e, applicationPath, e.getMessage());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RunnerException(RunnerExceptionCodes.APPLICATION_INTERRUPTED, e);
    }
  }

  private void getCurrentStage(String message, Consumer<String> stageConsumer) {
    if (message.contains("Downloading GE-PROTON")) {
      stageConsumer.accept("Downloading GE-PROTON");
    } else if (message.contains("Running")) {
      stageConsumer.accept("Running");
    }
  }

  public static boolean isWindowsExecutable(Path filePath) {
    byte[] bytes;

    try (InputStream inputStream = Files.newInputStream(filePath); ) {
      bytes = inputStream.readNBytes(2);
    } catch (IOException e) {
      throw new RunnerException(RunnerExceptionCodes.APPLICATION_PATH_INVALID, e, filePath);
    }

    // Windows executable starts with 'MZ'
    // https://en.wikipedia.org/wiki/DOS_MZ_executable
    return bytes.length == 2 && bytes[0] == 'M' && bytes[1] == 'Z';
  }

  public static boolean isRunnable(Path path) {
    if (!Files.isRegularFile(path)) return false;
    try (InputStream in = Files.newInputStream(path)) {
      byte[] h = in.readNBytes(4);
      boolean win = h.length >= 2 && h[0] == 'M' && h[1] == 'Z';
      boolean linux = h.length == 4 && h[0] == 0x7F && h[1] == 'E' && h[2] == 'L' && h[3] == 'F';
      boolean script = h.length >= 2 && h[0] == '#' && h[1] == '!';
      return win || ((linux || script) && Files.isExecutable(path));
    } catch (IOException e) {
      return false;
    }
  }
}
