package sk.upjs.ics.auth;

import java.util.Optional;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.dto.auth.UserProfileDto;

@Component
public class SessionStore {
  private record CurrentSession(TokenPair tokenPair, UserProfileDto userProfile) {}

  private CurrentSession session;

  public SessionStore() {}

  public void setSession(TokenPair tokenPair, UserProfileDto userProfile) {
    if (tokenPair == null && userProfile == null) return;

    this.session = new CurrentSession(tokenPair, userProfile);
  }

  public boolean isAuthenticated() {
    return this.session != null;
  }

  public void clearSession() {
    this.session = null;
  }

  public Optional<TokenPair> getTokenPair() {
    return Optional.ofNullable(this.session).map(CurrentSession::tokenPair);
  }

  public Optional<UserProfileDto> getUserProfile() {
    return Optional.ofNullable(this.session).map(CurrentSession::userProfile);
  }

  public UserProfileDto requireUserProfile() {
    return getUserProfile().orElseThrow(() -> new IllegalStateException("Required auth"));
  }
}
