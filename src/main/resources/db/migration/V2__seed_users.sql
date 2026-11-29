-- Plaintext password of each seeded user equals its username (BCrypt hashes).
INSERT INTO users (username, password_hash, enabled) VALUES
  ('test.user.1', '$2a$10$RV2uJlBBdK4vb.8zanhFhuynuQxjktWzGtnBtb0OeRjZWaQY0F8ja', TRUE),
  ('test.user.2', '$2a$10$Y9.QuJ5AOHozRb1QFUngaOz9p7FSl4eVKLeSA83uU5L4Dk/aFBbGG', TRUE),
  ('test.user.3', '$2a$10$wLd6fWA9IsJDbJl9ZXu79O/bEyyw4EJ6eibtsFMRTiA0.HH2F5doq', TRUE);

INSERT INTO user_roles (user_id, role)
SELECT id, 'STANDARD' FROM users WHERE username IN ('test.user.1', 'test.user.2');
