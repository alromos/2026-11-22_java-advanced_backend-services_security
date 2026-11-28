package by.alromos.java.advanced.security.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class UserEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String username;

  @Column(name = "password_salt", nullable = false)
  private String passwordSalt;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  protected UserEntity() {
  }

  public UserEntity(String username, String passwordSalt, String passwordHash) {
    this.username = username;
    this.passwordSalt = passwordSalt;
    this.passwordHash = passwordHash;
  }

  public Long getId() {
    return id;
  }

  public String getUsername() {
    return username;
  }

  public String getPasswordSalt() {
    return passwordSalt;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

}
