package by.alromos.java.advanced.security.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import by.alromos.java.advanced.security.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AdminControllerTests {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void adminListsAdminApis() throws Exception {
    mockMvc.perform(get("/admin").with(httpBasic("test.user.2@example.org", "test.user.2")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.apis[*].path").value(hasItem("/admin/blocked-users")));
  }

  @Test
  void adminWithBothRolesIsAllowed() throws Exception {
    mockMvc.perform(get("/admin").with(httpBasic("test.user.1@example.org", "test.user.1")))
        .andExpect(status().isOk());
  }

  @Test
  void userWithoutAdminRoleIsForbidden() throws Exception {
    mockMvc.perform(get("/admin").with(httpBasic("test.user.3@example.org", "test.user.3")))
        .andExpect(status().isForbidden());
    mockMvc.perform(get("/admin/blocked-users").with(httpBasic("test.user.3@example.org", "test.user.3")))
        .andExpect(status().isForbidden());
  }

  @Test
  void userWithoutRolesIsForbidden() throws Exception {
    mockMvc.perform(get("/admin").with(httpBasic("test.user.4@example.org", "test.user.4")))
        .andExpect(status().isForbidden());
  }

  @Test
  void anonymousIsUnauthorized() throws Exception {
    mockMvc.perform(get("/admin"))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(get("/admin/blocked-users"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void blockedUsersListsUserAfterThreeFailedLogins() throws Exception {
    for (int i = 0; i < 3; i++) {
      mockMvc.perform(
          post("/login")
              .param("username", "Blocked.Candidate@example.org")
              .param("password", "wrong")
              .with(csrf())
      );
    }

    mockMvc.perform(get("/admin/blocked-users").with(httpBasic("test.user.2@example.org", "test.user.2")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.blockedUsers[?(@.username == 'blocked.candidate@example.org')].blockedUntil")
            .isNotEmpty());
  }

}
