package by.alromos.java.advanced.security.secret;

import java.util.Optional;

public interface SecretStore {

  /** Stores the text as a one-time secret and returns the new opaque token. */
  String save(String text);

  /** Atomically reads and deletes the secret; empty if the token is unknown, used or malformed. */
  Optional<String> consume(String token);

}
