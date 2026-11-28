package by.alromos.java.advanced.security.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTests {

  private static final String EMAIL = "user@example.org";

  private MutableClock clock;
  private LoginAttemptService service;

  @BeforeEach
  void setUp() {
    clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
    service = new LoginAttemptService(clock);
  }

  @Test
  void isNotBlockedBeforeThirdFailure() {
    service.recordFailure(EMAIL);
    service.recordFailure(EMAIL);

    assertThat(service.isBlocked(EMAIL)).isFalse();
  }

  @Test
  void isBlockedAfterThirdFailure() {
    failTimes(3);

    assertThat(service.isBlocked(EMAIL)).isTrue();
  }

  @Test
  void blockIsCaseInsensitive() {
    failTimes(3);

    assertThat(service.isBlocked("USER@Example.org")).isTrue();
  }

  @Test
  void blockDoesNotAffectOtherUsers() {
    failTimes(3);

    assertThat(service.isBlocked("other@example.org")).isFalse();
  }

  @Test
  void blockExpiresAfterFiveMinutes() {
    failTimes(3);

    clock.advance(Duration.ofMinutes(5).minusSeconds(1));
    assertThat(service.isBlocked(EMAIL)).isTrue();

    clock.advance(Duration.ofSeconds(1));
    assertThat(service.isBlocked(EMAIL)).isFalse();
  }

  @Test
  void failuresStartOverAfterBlockExpires() {
    failTimes(3);
    clock.advance(LoginAttemptService.LOCK_DURATION);

    service.recordFailure(EMAIL);
    service.recordFailure(EMAIL);

    assertThat(service.isBlocked(EMAIL)).isFalse();
  }

  @Test
  void staleFailuresAreForgotten() {
    service.recordFailure(EMAIL);
    service.recordFailure(EMAIL);
    clock.advance(LoginAttemptService.LOCK_DURATION);

    service.recordFailure(EMAIL);

    assertThat(service.isBlocked(EMAIL)).isFalse();
  }

  @Test
  void blockedUsersListsOnlyActiveBlocks() {
    failTimes(3);
    service.recordFailure("other@example.org");

    assertThat(service.blockedUsers())
        .extracting(LoginAttemptService.BlockedUser::username)
        .containsExactly(EMAIL);

    clock.advance(LoginAttemptService.LOCK_DURATION);

    assertThat(service.blockedUsers()).isEmpty();
  }

  private void failTimes(int times) {
    for (int i = 0; i < times; i++) {
      service.recordFailure(EMAIL);
    }
  }

  private static final class MutableClock extends Clock {

    private Instant now;

    MutableClock(Instant now) {
      this.now = now;
    }

    void advance(Duration duration) {
      now = now.plus(duration);
    }

    @Override
    public java.time.ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(java.time.ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }

}
