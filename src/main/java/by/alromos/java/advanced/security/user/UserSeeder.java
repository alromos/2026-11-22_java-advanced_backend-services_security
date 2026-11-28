package by.alromos.java.advanced.security.user;

import by.alromos.java.advanced.security.user.UserSeedProperties.SeedUser;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class UserSeeder implements ApplicationRunner {

  private final UserSeedProperties properties;
  private final UserService userService;

  public UserSeeder(UserSeedProperties properties, UserService userService) {
    this.properties = properties;
    this.userService = userService;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (!properties.enabled()) {
      return;
    }

    for (SeedUser user : properties.users()) {
      if (!userService.exists(user.username())) {
        userService.createUser(user.username(), user.password());
      }
    }
  }

}
