package by.alromos.java.advanced.security.user;

import by.alromos.java.advanced.security.security.LoginAttemptService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

  private final UserRepository userRepository;
  private final LoginAttemptService loginAttemptService;

  public DatabaseUserDetailsService(UserRepository userRepository, LoginAttemptService loginAttemptService) {
    this.userRepository = userRepository;
    this.loginAttemptService = loginAttemptService;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    if (loginAttemptService.isBlocked(username)) {
      return User.withUsername(username).password("{noop}locked").accountLocked(true).build();
    }

    UserEntity user = userRepository.findByUsername(username)
        .orElseThrow(() -> new UsernameNotFoundException("User not found"));

    return User.withUsername(user.getUsername())
        .password(PasswordHasher.combine(user.getPasswordSalt(), user.getPasswordHash()))
        .roles(user.getRoles().stream().map(Roles::name).toArray(String[]::new))
        .build();
  }

}
