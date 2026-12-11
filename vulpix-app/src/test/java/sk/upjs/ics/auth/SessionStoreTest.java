package sk.upjs.ics.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sk.upjs.ics.dto.auth.TokenPair;
import sk.upjs.ics.dto.auth.UserProfileDto;

@ExtendWith(MockitoExtension.class)
public class SessionStoreTest {
  @Mock SystemTokenStore tokenStore;
  @InjectMocks SessionStore store;

  private final UserProfileDto profile =
      new UserProfileDto(UUID.randomUUID(), "me", "me@test.test", null, Instant.now(), null);

  @Test
  void setSessionSavesRefreshTokenAndAuthenticates() {
    store.setSession(new TokenPair("access", "refresh"), profile);

    assertTrue(store.isAuthenticated());
    assertEquals(profile, store.requireUserProfile());
    verify(tokenStore).saveToken("refresh");
  }

  @Test
  void setSessionWithNothingisIgnored() {
    store.setSession(null, null);
    assertFalse(store.isAuthenticated());
    verify(tokenStore, never()).saveToken(any());
  }

  @Test
  void clearSessionLogsOutAndDeletesToken() {
    store.setSession(new TokenPair("access", "refresh"), profile);
    store.clearSession();
    assertFalse(store.isAuthenticated());
    assertThrows(IllegalStateException.class, store::requireUserProfile);
    verify(tokenStore).deleteToken();
  }
}
