package by.alromos.java.advanced.security.controller;

import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class InfoController {

  @GetMapping("/info")
  public InfoResponse info() {
    return new InfoResponse(
        "Java Advanced Backend Services: Security",
        Instant.now()
    );
  }

  public record InfoResponse(
      String name,
      Instant timestamp
  ) {

  }

}
