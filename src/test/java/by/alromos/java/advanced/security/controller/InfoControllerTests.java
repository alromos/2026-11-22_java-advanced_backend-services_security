package by.alromos.java.advanced.security.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class InfoControllerTests {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void returnsTimestampForUserWithViewInfoRole() throws Exception {
    mockMvc.perform(get("/api/info").with(httpBasic("test.user.1@example.org", "test.user.1")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Java Advanced Backend Services: Security"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty());

    mockMvc.perform(get("/api/info").with(httpBasic("test.user.3@example.org", "test.user.3")))
        .andExpect(status().isOk());
  }

  @Test
  void rejectsUserWithoutViewInfoRole() throws Exception {
    mockMvc.perform(get("/api/info").with(httpBasic("test.user.2@example.org", "test.user.2")))
        .andExpect(status().isForbidden());
    mockMvc.perform(get("/api/info").with(httpBasic("test.user.4@example.org", "test.user.4")))
        .andExpect(status().isForbidden());
  }

  @Test
  void rejectsAnonymousRequest() throws Exception {
    mockMvc.perform(get("/api/info"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void rejectsWrongPassword() throws Exception {
    mockMvc.perform(get("/api/info").with(httpBasic("test.user.1@example.org", "test.user.0")))
        .andExpect(status().isUnauthorized());
  }

}
