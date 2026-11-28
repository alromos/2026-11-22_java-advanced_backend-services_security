package by.alromos.java.advanced.security.user;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;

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

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(
      name = "user_roles",
      joinColumns = @JoinColumn(
          name = "user_id"
      )
  )
  @Enumerated(EnumType.STRING)
  @Column(name = "role", nullable = false)
  private Set<Roles> roles = new HashSet<>();

  protected UserEntity() {
  }

  public UserEntity(String username, String passwordSalt, String passwordHash, Set<Roles> roles) {
    this.username = username;
    this.passwordSalt = passwordSalt;
    this.passwordHash = passwordHash;
    this.roles.addAll(roles);
  }

  public Set<Roles> getRoles() {
    return Set.copyOf(roles);
  }

  public void setRoles(Set<Roles> roles) {
    this.roles.clear();
    this.roles.addAll(roles);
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
