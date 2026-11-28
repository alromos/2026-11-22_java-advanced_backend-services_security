package by.alromos.java.advanced.security;

import org.springframework.boot.SpringApplication;

public class TestApplication {

  public static void main(String[] args) {
    SpringApplication.from(Application::main)
        .with(TestcontainersConfiguration.class)
        .withAdditionalProfiles("local")
        .run(args);
  }

}
