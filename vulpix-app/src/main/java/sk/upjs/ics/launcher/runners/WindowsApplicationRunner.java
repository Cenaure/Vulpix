package sk.upjs.ics.launcher.runners;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.function.Consumer;
import lombok.AllArgsConstructor;
import sk.upjs.ics.launcher.ApplicationLauncher;

@AllArgsConstructor
public class WindowsApplicationRunner implements IApplicationRunner {
  private final RunnerSpecifications _specifications;

  public final RunnerKind kind() {
    return RunnerKind.WINDOWS_NATIVE;
  }

  @Override
  public void run(Path applicationPath, Consumer<String> logConsumer)
      throws RunnerException, IOException, InterruptedException {
    Path exe = applicationPath.toAbsolutePath();

    if (!Files.isRegularFile(exe))
      throw new RunnerException(RunnerExceptionCodes.APPLICATION_PATH_INVALID, exe);
    if (!ApplicationLauncher.isWindowsExecutable(exe))
      throw new RunnerException(RunnerExceptionCodes.NOT_EXECUTABLE, exe);
    ProcessBuilder pb =
        new ProcessBuilder(exe.toString())
            // game loads its assets relative to the working directory
            .directory(exe.getParent().toFile())
            .redirectErrorStream(true);
    pb.command().addAll(_specifications.launchArgs());
    System.out.println("Command: " + pb.command());
    Process process;
    try {
      process = pb.start();
    } catch (IOException e) {
      throw new RunnerException(
          RunnerExceptionCodes.APPLICATION_LAUNCH_FAILED, e, exe, e.getMessage());
    }
    logConsumer.accept("Running");
    try (BufferedReader br = process.inputReader();
        BufferedWriter bw =
            Files.newBufferedWriter(
                Path.of("./windows-run.log"),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND)) {
      String line;
      while ((line = br.readLine()) != null) {
        bw.write(line);
        bw.newLine();
        logConsumer.accept(line);
      }
    }
    int exitCode = process.waitFor();
    System.out.println("Exit code: " + exitCode);
    if (exitCode != 0)
      throw new RunnerException(RunnerExceptionCodes.APPLICATION_EXITED_WITH_ERROR, exitCode);
  }
}
