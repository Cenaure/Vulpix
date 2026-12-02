package sk.upjs.ics.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.dao.AuthDao;
import sk.upjs.ics.dto.auth.SignInDto;
import sk.upjs.ics.dto.auth.SignUpDto;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.dto.auth.UserProfileDto;

@Component
@RequiredArgsConstructor
public class AuthService {
  private final SessionStore store;
  private final AuthDao authDao;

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
  }
  // todo other authDao methods
}
