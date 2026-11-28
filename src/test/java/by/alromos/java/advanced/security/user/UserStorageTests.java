package by.alromos.java.advanced.security.user;

import static org.assertj.core.api.Assertions.assertThat;

import by.alromos.java.advanced.security.TestcontainersConfiguration;
import java.util.Set;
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
    assertThat(userRepository.existsByUsername("test.user.3@example.org")).isTrue();
    assertThat(userRepository.existsByUsername("test.user.4@example.org")).isTrue();
  }

  @Test
  void seedUsersHaveConfiguredRoles() {
    assertThat(rolesOf("test.user.1@example.org")).containsExactlyInAnyOrder(Roles.VIEW_ADMIN, Roles.VIEW_INFO);
    assertThat(rolesOf("test.user.2@example.org")).containsExactly(Roles.VIEW_ADMIN);
    assertThat(rolesOf("test.user.3@example.org")).containsExactly(Roles.VIEW_INFO);
    assertThat(rolesOf("test.user.4@example.org")).isEmpty();
  }

  private Set<Roles> rolesOf(String username) {
    return userRepository.findByUsername(username).orElseThrow().getRoles();
  }

  @Test
  void sameRawPasswordGetsDifferentSaltAndHashPerUser() {
    UserEntity first = userService.createUser("salt.user.1@example.org", "same-password");
    UserEntity second = userService.createUser("salt.user.2@example.org", "same-password");

    assertThat(first.getPasswordSalt()).isNotEqualTo(second.getPasswordSalt());
    assertThat(first.getPasswordHash()).isNotEqualTo(second.getPasswordHash());
  }

}
