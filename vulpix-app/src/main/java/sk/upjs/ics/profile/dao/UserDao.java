package sk.upjs.ics.profile.dao;

import java.util.Optional;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.dto.user.UserDto;

public interface UserDao {
  UserProfileDto updateAvatar(String fileName, byte[] image);

  Optional<UserDto> search(String username);

  void deactivate();
}
