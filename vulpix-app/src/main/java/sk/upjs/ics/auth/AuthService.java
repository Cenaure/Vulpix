package sk.upjs.ics.auth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.dao.AuthDao;
import sk.upjs.ics.dto.auth.*;
import sk.upjs.ics.profile.service.UserService;

@Component
@RequiredArgsConstructor
public class AuthService {
  private final SessionStore store;
  private final AuthDao authDao;
  private final SystemTokenStore systemTokenStore;
  private final UserService userService;

  // restores session using refresh token saved on disk
  public boolean tryToLoadSession() {
    Optional<String> refreshToken = this.systemTokenStore.loadToken();
    if (refreshToken.isEmpty()) return false;

    try {
      TokenPair tokenPair = this.authDao.refresh(new RefreshDto(refreshToken.get()));
      store.setSession(tokenPair, null);
      store.setSession(tokenPair, this.authDao.me());
      return true;
    } catch (RuntimeException e) {
      store.clearSession();
      return false;
    }
  }

  public void signIn(SignInDto dto) {
    TokenPair tokens = authDao.signIn(dto);
    store.setSession(tokens, null);
    UserProfileDto user = authDao.me();
    store.setSession(tokens, user);
  }

  public void signUp(SignUpDto dto) {
    TokenPair tokens = authDao.signUp(dto);
    store.setSession(tokens, null);
    UserProfileDto user = authDao.me();
    store.setSession(tokens, user);

    try {
      userService.setRandomAvatar();
    } catch (RuntimeException ignored) {
    }
  }

  public void logout() {
    authDao.logout();
    store.clearSession();
  }

  public void refresh() {
    Optional<String> refreshToken = this.systemTokenStore.loadToken();
    if (refreshToken.isEmpty()) return;

    TokenPair tokens = authDao.refresh(new RefreshDto(refreshToken.get()));
    store.setSession(tokens, null);
    UserProfileDto user = authDao.me();
    store.setSession(tokens, user);
  }

  public List<SessionDto> mySessions() {
    return authDao.mySessions().sessions();
  }

  public void revokeAllSessions() {
    try {
      authDao.revokeAllSessions();
    } finally {
      store.clearSession();
    }
  }

  public Optional<UUID> currentSessionId() {
    return store
        .getTokenPair()
        .map(TokenPair::accessToken)
        .map(
            token -> {
              String payload =
                  new String(
                      Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
              Matcher m = Pattern.compile("\"sessionId\"\\s*:\\s*\"([^\"]+)\"").matcher(payload);
              return m.find() ? UUID.fromString(m.group(1)) : null;
            });
  }

  // todo other authDao methods
}
