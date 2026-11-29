package by.alromos.java.advanced.security.secret;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisSecretStore implements SecretStore {

  private static final String KEY_PREFIX = "secret:";
  private static final Duration TTL = Duration.ofHours(24);
  private static final int TOKEN_BYTES = 32;
  // 32 bytes in unpadded Base64url is always exactly 43 characters.
  private static final Pattern TOKEN_SHAPE = Pattern.compile("[A-Za-z0-9_-]{43}");

  private final SecureRandom random = new SecureRandom();
  private final StringRedisTemplate redis;

  public RedisSecretStore(StringRedisTemplate redis) {
    this.redis = redis;
  }

  @Override
  public String save(String text) {
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    redis.opsForValue().set(KEY_PREFIX + token, text, TTL);
    return token;
  }

  @Override
  public Optional<String> consume(String token) {
    // Cheap shape check: anything that cannot be a token we issued never reaches Redis.
    if (token == null || !TOKEN_SHAPE.matcher(token).matches()) {
      return Optional.empty();
    }
    return Optional.ofNullable(redis.opsForValue().getAndDelete(KEY_PREFIX + token));
  }

}
