package by.alromos.java.advanced.security.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PasswordHasherTests {

  private final PasswordHasher hasher = new PasswordHasher(new PasswordHashProperties(1_000));

  @Test
  void differentIterationCountsProduceDifferentHashes() {
    String salt = hasher.generateSalt();
    PasswordHasher other = new PasswordHasher(new PasswordHashProperties(2_000));

    assertThat(hasher.hash("secret", salt)).isNotEqualTo(other.hash("secret", salt));
  }

  @Test
  void rejectsNonPositiveIterations() {
    assertThatThrownBy(() -> new PasswordHashProperties(0)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void generatesDifferentSaltEachTime() {
    assertThat(hasher.generateSalt()).isNotEqualTo(hasher.generateSalt());
  }

  @Test
  void sameSaltAndPasswordProduceSameHash() {
    String salt = hasher.generateSalt();

    assertThat(hasher.hash("secret", salt)).isEqualTo(hasher.hash("secret", salt));
  }

  @Test
  void differentSaltsProduceDifferentHashes() {
    String hash1 = hasher.hash("secret", hasher.generateSalt());
    String hash2 = hasher.hash("secret", hasher.generateSalt());

    assertThat(hash1).isNotEqualTo(hash2);
  }

  @Test
  void matchesOnlyCorrectPassword() {
    String salt = hasher.generateSalt();
    String hash = hasher.hash("secret", salt);

    String encoded = PasswordHasher.combine(salt, hash);

    assertThat(hasher.matches("secret", encoded)).isTrue();
    assertThat(hasher.matches("Secret", encoded)).isFalse();
  }

  @Test
  void encodeProducesVerifiableSaltedValue() {
    String first = hasher.encode("secret");
    String second = hasher.encode("secret");

    assertThat(first).isNotEqualTo(second);
    assertThat(hasher.matches("secret", first)).isTrue();
    assertThat(hasher.matches("secret", "malformed")).isFalse();
  }

}
