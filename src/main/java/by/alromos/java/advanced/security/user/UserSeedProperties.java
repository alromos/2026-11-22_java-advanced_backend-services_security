package by.alromos.java.advanced.security.user;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(
    prefix = "java-advanced-security.seed"
)
public record UserSeedProperties(
    boolean enabled,
    List<SeedUser> users
) {

  public UserSeedProperties {
    users = users == null ? List.of() : List.copyOf(users);
  }

  public record SeedUser(
      String username,
      String password
  ) {

  }

}
