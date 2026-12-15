package sk.upjs.ics.util.http;

import lombok.Getter;
import sk.upjs.ics.exceptions.ApiExceptionCodes;

@Getter
public class ApiException extends RuntimeException {
  private final int status;

  private final ApiExceptionCodes code;

  public ApiException(int status, ApiExceptionCodes code) {
    super("HTTP " + status + (code != null ? " " + code : ""));
    this.status = status;
    this.code = code;
  }
}
