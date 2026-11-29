package by.alromos.java.advanced.security.user;

import static org.assertj.core.api.Assertions.assertThat;

import by.alromos.java.advanced.security.TestcontainersConfiguration;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class UserRepositoryTest {

  @Autowired
  private UserRepository userRepository;

  @Test
  void seedsThreeUsers() {
    for (String username : Set.of("test.user.1", "test.user.2", "test.user.3")) {
      assertThat(userRepository.findByUsername(username))
          .hasValueSatisfying(user -> assertThat(user.isEnabled()).isTrue());
    }
  }

  @Test
  void rolesComeFromJoinedTable() {
    assertThat(userRepository.findByUsername("test.user.1").orElseThrow().getRoles())
        .isEqualTo(Set.of("STANDARD"));
    assertThat(userRepository.findByUsername("test.user.2").orElseThrow().getRoles())
        .isEqualTo(Set.of("STANDARD"));
    assertThat(userRepository.findByUsername("test.user.3").orElseThrow().getRoles()).isEmpty();
  }

  @Test
  void passwordsAreBcryptHashes() {
    for (String username : Set.of("test.user.1", "test.user.2", "test.user.3")) {
      assertThat(userRepository.findByUsername(username).orElseThrow().getPasswordHash())
          .startsWith("$2");
    }
  }

}
