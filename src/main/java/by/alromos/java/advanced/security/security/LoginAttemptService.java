package by.alromos.java.advanced.security.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Service;

@Service
public class LoginAttemptService {

  static final int MAX_FAILED_ATTEMPTS = 3;
  static final Duration LOCK_DURATION = Duration.ofMinutes(5);
  private static final int SWEEP_THRESHOLD = 1000;

  private final Clock clock;
  private final ConcurrentHashMap<String, Attempts> attempts = new ConcurrentHashMap<>();

  public LoginAttemptService(Clock clock) {
    this.clock = clock;
  }

  public boolean isBlocked(String username) {
    Attempts current = attempts.get(normalize(username));
    return current != null && current.isLocked(clock.instant());
  }

  public List<BlockedUser> blockedUsers() {
    Instant now = clock.instant();
    return attempts.entrySet().stream()
        .filter(entry -> entry.getValue().isLocked(now))
        .map(entry -> new BlockedUser(entry.getKey(), entry.getValue().lockedUntil()))
        .sorted(Comparator.comparing(BlockedUser::username))
        .toList();
  }

  public record BlockedUser(String username, Instant blockedUntil) {

  }

  @EventListener
  void onFailure(AuthenticationFailureBadCredentialsEvent event) {
    recordFailure(event.getAuthentication().getName());
  }

  @EventListener
  void onSuccess(AuthenticationSuccessEvent event) {
    attempts.remove(normalize(event.getAuthentication().getName()));
  }

  void recordFailure(String username) {
    Instant now = clock.instant();
    if (attempts.size() > SWEEP_THRESHOLD) {
      attempts.values().removeIf(a -> a.isStale(now));
    }
    attempts.compute(normalize(username), (key, current) -> {
      if (current == null || current.isStale(now)) {
        current = new Attempts(0, null, now);
      }
      int failures = current.failures() + 1;
      Instant lockedUntil = failures >= MAX_FAILED_ATTEMPTS ? now.plus(LOCK_DURATION) : null;
      return new Attempts(failures, lockedUntil, now);
    });
  }

  private static String normalize(String username) {
    return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
  }

  private record Attempts(int failures, Instant lockedUntil, Instant lastFailure) {

    boolean isLocked(Instant now) {
      return lockedUntil != null && now.isBefore(lockedUntil);
    }

    boolean isStale(Instant now) {
      Instant expiry = lockedUntil != null ? lockedUntil : lastFailure.plus(LOCK_DURATION);
      return !now.isBefore(expiry);
    }
  }

}
