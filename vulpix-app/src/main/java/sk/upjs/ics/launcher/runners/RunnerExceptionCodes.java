package sk.upjs.ics.launcher.runners;

// messages live under "error.launcher.<CODE>" in lang_*.properties, args are listed per code
public enum RunnerExceptionCodes {
  APPLICATION_PATH_INVALID, // {0} path
  NOT_EXECUTABLE, // {0} path
  APPLICATION_LAUNCH_FAILED, // {0} path, {1} cause
  APPLICATION_INTERRUPTED,
  APPLICATION_EXITED_WITH_ERROR, // {0} exit code
  UMU_NOT_INSTALLED,
  PROTON_NOT_FOUND, // {0} proton path
  UNSUPPORTED_OS
}
