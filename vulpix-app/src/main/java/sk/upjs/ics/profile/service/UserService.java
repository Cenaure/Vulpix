package sk.upjs.ics.profile.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sk.upjs.ics.auth.SessionStore;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.profile.dao.UserDao;

@Component
@RequiredArgsConstructor
public class UserService {
  private static final List<String> RANDOM_AVATARS =
      List.of("random-avatar-1.png", "random-avatar-2.png", "random-avatar-3.png");

  private final SessionStore store;
  private final UserDao userDao;

  // region: # Avatar

  public UserProfileDto updateAvatar(Path file) {
    try {
      return updateAvatar(file.getFileName().toString(), Files.readAllBytes(file));
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read avatar " + file, e);
    }
  }

  // picks one of the bundled avatars from resources/images
  public UserProfileDto setRandomAvatar() {
    String fileName =
        RANDOM_AVATARS.get(ThreadLocalRandom.current().nextInt(RANDOM_AVATARS.size()));

    try (InputStream in = getClass().getResourceAsStream("/images/" + fileName)) {
      if (in == null) throw new IllegalStateException("Missing avatar resource " + fileName);
      return updateAvatar(fileName, in.readAllBytes());
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read avatar resource " + fileName, e);
    }
  }

  private UserProfileDto updateAvatar(String fileName, byte[] image) {
    UserProfileDto user = userDao.updateAvatar(fileName, image);
    store.setSession(store.getTokenPair().orElse(null), user);
    return user;
  }

  // endregion: # Avatar

  public Optional<UserDto> search(String username) {
    return userDao.search(username);
  }

  public void deactivate() {
    try {
      userDao.deactivate();
    } finally {
      store.clearSession();
    }
  }
}
