package by.alromos.java.advanced.security.user;

import org.springframework.stereotype.Service;

@Service
public class UserService {

  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;

  public UserService(UserRepository userRepository, PasswordHasher passwordHasher) {
    this.userRepository = userRepository;
    this.passwordHasher = passwordHasher;
  }

  public UserEntity createUser(String username, String rawPassword) {
    String salt = passwordHasher.generateSalt();
    String hash = passwordHasher.hash(rawPassword, salt);
    return userRepository.save(new UserEntity(username, salt, hash));
  }

  public boolean exists(String username) {
    return userRepository.existsByUsername(username);
  }

}
