package sk.upjs.ics.auth.dao;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.auth.*;
import sk.upjs.ics.util.http.Http;

@Component
@Primary
@RequiredArgsConstructor
public class RestAuthDao implements AuthDao {
  private final Http http;

  @Override
  public TokenPair signIn(SignInDto dto) {
    return http.post("/auth/sign-in", dto, TokenPair.class);
  }

  @Override
  public TokenPair signUp(SignUpDto dto) {
    return http.post("/auth/sign-up", dto, TokenPair.class);
  }

  @Override
  public void logout() {
    http.post("/auth/logout");
  }

  @Override
  public void revokeAllSessions() {
    http.post("/auth/revoke-all-sessions");
  }

  @Override
  public TokenPair refresh(RefreshDto dto) {
    return http.post("/auth/refresh", dto, TokenPair.class);
  }

  @Override
  public UserProfileDto me() {
    return http.get("/auth/me", UserProfileDto.class);
  }

  @Override
  public GetUserSessionsDto mySessions() {
    return http.get("/auth/my-sessions", GetUserSessionsDto.class);
  }
}
