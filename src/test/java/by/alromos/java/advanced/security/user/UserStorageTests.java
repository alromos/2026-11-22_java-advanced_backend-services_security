package by.alromos.java.advanced.security.user;

import static org.assertj.core.api.Assertions.assertThat;

import by.alromos.java.advanced.security.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class UserStorageTests {

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private UserService userService;

  @Test
  void seedUserIsPersistedWithSaltAndHashedPassword() {
    UserEntity user = userRepository.findByUsername("test.user.1@example.org").orElseThrow();

    assertThat(user.getPasswordSalt()).isNotBlank();
    assertThat(user.getPasswordHash()).isNotBlank().isNotEqualTo("test.user.1");
  }

  @Test
  void allConfiguredSeedUsersArePersisted() {
    assertThat(userRepository.existsByUsername("test.user.1@example.org")).isTrue();
    assertThat(userRepository.existsByUsername("test.user.2@example.org")).isTrue();
  }

  @Test
  void sameRawPasswordGetsDifferentSaltAndHashPerUser() {
    UserEntity first = userService.createUser("salt.user.1@example.org", "same-password");
    UserEntity second = userService.createUser("salt.user.2@example.org", "same-password");

    assertThat(first.getPasswordSalt()).isNotEqualTo(second.getPasswordSalt());
    assertThat(first.getPasswordHash()).isNotEqualTo(second.getPasswordHash());
  }

}
