package sk.upjs.ics.auth.dao;

import sk.upjs.ics.dto.auth.*;

public interface AuthDao {
  TokenPair signIn(SignInDto dto);

  TokenPair signUp(SignUpDto dto);

  void logout();

  void revokeAllSessions();

  TokenPair refresh(RefreshDto dto);

  UserProfileDto me();

  GetUserSessionsDto mySessions();
}
