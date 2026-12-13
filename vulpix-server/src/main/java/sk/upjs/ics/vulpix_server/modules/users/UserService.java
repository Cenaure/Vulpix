package sk.upjs.ics.vulpix_server.modules.users;

import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import sk.upjs.ics.exceptions.ApiExceptionCodes;
import sk.upjs.ics.vulpix_server.common.exceptions.ConflictException;
import sk.upjs.ics.vulpix_server.common.exceptions.NotFoundException;
import sk.upjs.ics.vulpix_server.common.utils.PasswordHashing;
import sk.upjs.ics.vulpix_server.modules.auth.SessionService;
import sk.upjs.ics.vulpix_server.modules.media.MediaService;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@Service
@RequiredArgsConstructor
public class UserService {
  private final PasswordHashing passwordHashing;
  private final UserRepository userRepository;
  private final MediaService mediaService;
  private final SessionService sessionService;

  public User create(String username, String email, String password, UUID avatarImg) {
    boolean emailTaken = this.userRepository.findByEmail(email).isPresent();
    if (emailTaken) throw new ConflictException(ApiExceptionCodes.EMAIL_TAKEN);

    boolean usernameTaken = this.userRepository.findByUsername(username).isPresent();
    if (usernameTaken) throw new ConflictException(ApiExceptionCodes.USERNAME_TAKEN);

    String passwordHash = this.passwordHashing.encode(password);
    return this.userRepository.create(username, email, passwordHash, avatarImg);
  }

  // region: # Find

  public User findById(UUID id) {
    return this.userRepository
        .findById(id)
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.USER_NOT_FOUND));
  }

  public Optional<User> findByEmail(String email) {
    return this.userRepository.findByEmail(email);
  }

  public Optional<User> findByUsername(String username) {
    return this.userRepository.findByUsername(username);
  }

  // endregion: # Find

  // region: # Modify
  @Transactional
  public void deactivate(UUID id) {
    this.userRepository
        .deactivate(id)
        .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.USER_NOT_FOUND));

    this.sessionService.revokeAllSessions(id);
  }

  public User updateAvatar(User user, MultipartFile file) {
    UUID imageId = this.mediaService.save(file);

    User updated =
        this.userRepository
            .updateAvatar(user.id(), imageId)
            .orElseThrow(() -> new NotFoundException(ApiExceptionCodes.USER_NOT_FOUND));

    this.mediaService.deleteIfExists(user.avatarImg());

    return updated;
  }

  public void updateLastLoginDate(UUID id) {
    this.userRepository.updateLastLoginDate(id);
  }

  public void updateLastSeen(UUID id) {
    this.userRepository.updateLastSeen(id);
  }

  // endregion: # Modify

  public Integer count() {
    return this.userRepository.count();
  }
}
