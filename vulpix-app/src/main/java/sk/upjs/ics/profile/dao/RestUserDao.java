package sk.upjs.ics.profile.dao;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import sk.upjs.ics.dto.auth.UserProfileDto;
import sk.upjs.ics.dto.user.UserDto;
import sk.upjs.ics.util.http.Http;

@Component
@Primary
@RequiredArgsConstructor
public class RestUserDao implements UserDao {
  private final Http http;

  @Override
  public UserProfileDto updateAvatar(String fileName, byte[] image) {
    return http.patchFile("/users/avatar", "file", fileName, image, UserProfileDto.class);
  }

  @Override
  public Optional<UserDto> search(String username) {
    String query = URLEncoder.encode(username, StandardCharsets.UTF_8);
    return Optional.ofNullable(http.get("/users/search?username=" + query, UserDto.class));
  }

  @Override
  public void deactivate() {
    http.post("/users/deactivate");
  }
}
