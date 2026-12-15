package sk.upjs.ics.launcher.runners;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.function.Consumer;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class LinuxNativeApplicationRunner implements IApplicationRunner {
  private final RunnerSpecifications _specifications;

  public final RunnerKind kind() {
    return RunnerKind.LINUX_NATIVE;
  }
  ;

  @Override
  public void run(Path applicationPath, Consumer<String> logConsumer)
      throws RunnerException, IOException, InterruptedException {
    if (!Files.exists(applicationPath))
      throw new RunnerException(RunnerExceptionCodes.APPLICATION_PATH_INVALID, applicationPath);

    int exitCode = this.nativeRun(applicationPath, Path.of("./native-run.log"), logConsumer);
    System.out.println("Exit code: " + exitCode);
    if (exitCode != 0)
      throw new RunnerException(RunnerExceptionCodes.APPLICATION_EXITED_WITH_ERROR, exitCode);
  }

  private int nativeRun(Path applicationPath, Path logPath, Consumer<String> logConsumer)
      throws IOException, InterruptedException {
    if (!isExecutable(applicationPath))
      throw new RunnerException(RunnerExceptionCodes.NOT_EXECUTABLE, applicationPath);

    ProcessBuilder pb = new ProcessBuilder().command(applicationPath.toAbsolutePath().toString());

    pb.command().addAll(_specifications.launchArgs());
    System.out.println("Command: " + pb.command());

    pb.redirectErrorStream(true);
    Process process;
    try {
      process = pb.start();
    } catch (IOException e) {
      throw new RunnerException(
          RunnerExceptionCodes.APPLICATION_LAUNCH_FAILED, e, applicationPath, e.getMessage());
    }
    logConsumer.accept("Running");

    try (BufferedReader bufferedReader =
            new BufferedReader(new InputStreamReader(process.getInputStream()));
        BufferedWriter logFile =
            Files.newBufferedWriter(
                logPath, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
      String line;
      while ((line = bufferedReader.readLine()) != null) {
        System.out.println(line);
        logFile.write(line);
        logFile.newLine();
        logConsumer.accept(line);
      }
    }

    // returns exit code
    return process.waitFor();
  }

  private boolean isExecutable(Path applicationPath) {
    return Files.isExecutable(applicationPath);
  }
}
