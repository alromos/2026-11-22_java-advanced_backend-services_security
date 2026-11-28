package by.alromos.java.advanced.security.user;

import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;

  public UserService(UserRepository userRepository, PasswordHasher passwordHasher) {
    this.userRepository = userRepository;
    this.passwordHasher = passwordHasher;
  }

  public UserEntity createUser(String username, String rawPassword) {
    return createUser(username, rawPassword, Set.of());
  }

  public UserEntity createUser(String username, String rawPassword, Set<Roles> roles) {
    String salt = passwordHasher.generateSalt();
    String hash = passwordHasher.hash(rawPassword, salt);
    return userRepository.save(new UserEntity(username, salt, hash, roles));
  }

  @Transactional
  public void replaceRoles(String username, Set<Roles> roles) {
    userRepository.findByUsername(username).orElseThrow().setRoles(roles);
  }

  public boolean exists(String username) {
    return userRepository.existsByUsername(username);
  }

}
