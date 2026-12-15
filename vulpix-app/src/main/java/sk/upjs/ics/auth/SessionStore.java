package sk.upjs.ics.auth;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.dto.auth.UserProfileDto;

@Component
@RequiredArgsConstructor
public class SessionStore {
  private final SystemTokenStore systemTokenStore;

  private record CurrentSession(TokenPair tokenPair, UserProfileDto userProfile) {}

  private CurrentSession session;

  public void setSession(TokenPair tokenPair, UserProfileDto userProfile) {
    if (tokenPair == null && userProfile == null) return;

    this.session = new CurrentSession(tokenPair, userProfile);

    if (tokenPair != null) {
      systemTokenStore.saveToken(tokenPair.refreshToken());
    }
  }

  public boolean isAuthenticated() {
    return this.session != null;
  }

  public void clearSession() {
    this.session = null;
    systemTokenStore.deleteToken();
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
