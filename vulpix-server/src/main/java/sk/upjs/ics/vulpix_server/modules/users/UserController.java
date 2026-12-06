package sk.upjs.ics.vulpix_server.modules.users;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.vulpix_server.modules.auth.AuthService;
import sk.upjs.ics.vulpix_server.modules.users.entities.User;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {
  private final AuthService authService;
  private final UserService userService;

  @PostMapping("/deactivate")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deactivate(@AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    this.userService.deactivate(userId);
  }

  @PatchMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public UserProfileDto updateAvatar(
      @RequestParam("file") MultipartFile file, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    User user = this.authService.getMe(userId);

    return this.userService.updateAvatar(user, file).toUserProfileDto();
  }

  @GetMapping("/search")
  public ResponseEntity<UserDto> search(
      @RequestParam String username
  ) {
    return this.userService.findByUsername(username)
        .map(User::toUserDto)
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.noContent().build());
  }
}
