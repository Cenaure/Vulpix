package sk.upjs.ics.vulpix_server.common.exceptions;

import org.springframework.http.HttpStatus;
import sk.upjs.ics.exceptions.ApiExceptionCodes;

public final class BadGatewayException extends HttpException {
  public BadGatewayException(ApiExceptionCodes code) {
    super(HttpStatus.BAD_GATEWAY, code);
  }
}
