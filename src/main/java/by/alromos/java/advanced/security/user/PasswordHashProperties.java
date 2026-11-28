package by.alromos.java.advanced.security.user;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(
    prefix = "java-advanced-security.password"
)
public record PasswordHashProperties(
    int iterations
) {

  public PasswordHashProperties {
    if (iterations <= 0) {
      throw new IllegalArgumentException("java-advanced-security.password.iterations must be positive");
    }
  }

}
