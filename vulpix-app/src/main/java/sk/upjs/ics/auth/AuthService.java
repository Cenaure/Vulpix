package sk.upjs.ics.auth;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.dao.AuthDao;
import sk.upjs.ics.dto.auth.*;

@Component
@RequiredArgsConstructor
public class AuthService {
  private final SessionStore store;
  private final AuthDao authDao;
  private final SystemTokenStore systemTokenStore;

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

  // todo other authDao methods
}
