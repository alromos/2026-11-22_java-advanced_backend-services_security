package by.alromos.java.advanced.security.secret;

import static org.assertj.core.api.Assertions.assertThat;

import by.alromos.java.advanced.security.TestcontainersConfiguration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RedisSecretStoreTest {

  @Autowired
  private SecretStore secretStore;

  @Autowired
  private StringRedisTemplate redis;

  @Test
  void saveThenConsumeReturnsTextOnce() {
    String token = secretStore.save("top secret");

    assertThat(secretStore.consume(token)).contains("top secret");
    assertThat(secretStore.consume(token)).isEmpty();
    assertThat(redis.hasKey("secret:" + token)).isFalse();
  }

  @Test
  void tokenIsBase64UrlOf32Bytes() {
    String first = secretStore.save("a");
    String second = secretStore.save("b");

    assertThat(first).hasSize(43).matches("[A-Za-z0-9_-]{43}");
    assertThat(second).hasSize(43).matches("[A-Za-z0-9_-]{43}");
    assertThat(first).isNotEqualTo(second);
  }

  @Test
  void keyHasTtlOf24Hours() {
    String token = secretStore.save("ttl");

    Long ttl = redis.getExpire("secret:" + token, TimeUnit.SECONDS);

    assertThat(ttl).isNotNull().isLessThanOrEqualTo(86_400L).isGreaterThan(86_300L);
  }

  @Test
  void consumeUnknownTokenIsEmpty() {
    String validShapeButUnknown = "A".repeat(43);
    assertThat(secretStore.consume(validShapeButUnknown)).isEmpty();
    assertThat(secretStore.consume("")).isEmpty();
    assertThat(secretStore.consume("x".repeat(5_000))).isEmpty();
    assertThat(secretStore.consume("a*b\nc:d")).isEmpty();
    assertThat(secretStore.consume("*")).isEmpty();
  }

  @Test
  void consumeOfMalformedTokenDoesNotTouchStoredSecrets() {
    String token = secretStore.save("keep me");

    assertThat(secretStore.consume("*")).isEmpty();
    assertThat(secretStore.consume(token + "\n")).isEmpty();
    assertThat(secretStore.consume(null)).isEmpty();

    assertThat(secretStore.consume(token)).contains("keep me");
  }

  @Test
  void concurrentConsumeYieldsExactlyOneWinner() throws Exception {
    int threads = 32;
    String token = secretStore.save("only once");
    CountDownLatch ready = new CountDownLatch(threads);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    try {
      List<Future<Optional<String>>> futures = new ArrayList<>();
      for (int i = 0; i < threads; i++) {
        futures.add(pool.submit(() -> {
          ready.countDown();
          start.await();
          return secretStore.consume(token);
        }));
      }
      assertThat(ready.await(30, TimeUnit.SECONDS)).isTrue();
      start.countDown();

      int winners = 0;
      for (Future<Optional<String>> future : futures) {
        Optional<String> result = future.get(30, TimeUnit.SECONDS);
        if (result.isPresent()) {
          assertThat(result).contains("only once");
          winners++;
        }
      }
      assertThat(winners).isEqualTo(1);
    } finally {
      pool.shutdownNow();
    }
  }

}
