package by.alromos.java.advanced.security.user;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordHasher implements PasswordEncoder {

  private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
  private static final int SALT_BYTES = 16;
  private static final int HASH_BITS = 256;
  private static final String SEPARATOR = "$";

  private final SecureRandom secureRandom = new SecureRandom();
  private final int iterations;

  public PasswordHasher(PasswordHashProperties properties) {
    this.iterations = properties.iterations();
  }

  public String generateSalt() {
    byte[] salt = new byte[SALT_BYTES];
    secureRandom.nextBytes(salt);
    return Base64.getEncoder().encodeToString(salt);
  }

  public String hash(String rawPassword, String salt) {
    PBEKeySpec spec = new PBEKeySpec(
        rawPassword.toCharArray(),
        Base64.getDecoder().decode(salt),
        iterations,
        HASH_BITS
    );
    try {
      byte[] hash = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
      return Base64.getEncoder().encodeToString(hash);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("Password hashing failed", e);
    } finally {
      spec.clearPassword();
    }
  }

  public static String combine(String salt, String hash) {
    return salt + SEPARATOR + hash;
  }

  @Override
  public String encode(CharSequence rawPassword) {
    String salt = generateSalt();
    return combine(salt, hash(rawPassword.toString(), salt));
  }

  @Override
  public boolean matches(CharSequence rawPassword, String encodedPassword) {
    int separator = encodedPassword.indexOf(SEPARATOR);
    if (separator < 0) {
      return false;
    }

    String salt = encodedPassword.substring(0, separator);
    String expectedHash = encodedPassword.substring(separator + 1);
    byte[] actual = hash(rawPassword.toString(), salt).getBytes(StandardCharsets.UTF_8);
    byte[] expected = expectedHash.getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(actual, expected);
  }

}
