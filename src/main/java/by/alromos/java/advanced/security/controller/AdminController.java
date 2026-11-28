package by.alromos.java.advanced.security.controller;

import by.alromos.java.advanced.security.controller.AboutController.AboutResponse;
import by.alromos.java.advanced.security.controller.AboutController.ApiDescription;
import by.alromos.java.advanced.security.security.LoginAttemptService;
import by.alromos.java.advanced.security.security.LoginAttemptService.BlockedUser;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class AdminController {

  private final LoginAttemptService loginAttemptService;

  public AdminController(LoginAttemptService loginAttemptService) {
    this.loginAttemptService = loginAttemptService;
  }

  @GetMapping
  public AboutResponse admin() {
    return new AboutResponse(
        List.of(
            new ApiDescription(
                "GET",
                "/admin",
                true,
                "Describes the admin-only APIs. Requires the VIEW_ADMIN role."
            ),
            new ApiDescription(
                "GET",
                "/admin/blocked-users",
                true,
                "Lists users currently blocked after too many failed logins. Requires the VIEW_ADMIN role."
            )
        )
    );
  }

  @GetMapping("/blocked-users")
  public BlockedUsersResponse blockedUsers() {
    return new BlockedUsersResponse(loginAttemptService.blockedUsers());
  }

  public record BlockedUsersResponse(
      List<BlockedUser> blockedUsers
  ) {

  }

}
