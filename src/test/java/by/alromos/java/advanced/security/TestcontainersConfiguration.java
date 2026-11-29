package by.alromos.java.advanced.security;

import com.redis.testcontainers.RedisContainer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return new PostgreSQLContainer(DockerImageName.parse("postgres:19.0-alpine3.24"));
  }

  @Bean
  @ServiceConnection
  RedisContainer redis() {
    return new RedisContainer(DockerImageName.parse("redis:8.12.0-alpine3.23"));
  }

}
