package by.alromos.java.advanced.security.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AboutController {

  @GetMapping("/about")
  @SecurityRequirements
  public AboutResponse about() {
    return new AboutResponse(
        List.of(
            new ApiDescription(
                "GET",
                "/api/about",
                false,
                "Describes the available APIs and how to use them."
            ),
            new ApiDescription(
                "GET",
                "/api/info",
                true,
                "Returns the application name and the current server timestamp. Requires the VIEW_INFO role."
            )
        )
    );
  }

  public record AboutResponse(
      List<ApiDescription> apis
  ) {

  }

  public record ApiDescription(
      String method,
      String path,
      boolean authenticationRequired,
      String description
  ) {

  }

}
