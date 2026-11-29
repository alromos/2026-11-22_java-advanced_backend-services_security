package by.alromos.java.advanced.security.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import by.alromos.java.advanced.security.TestcontainersConfiguration;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityConfigTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Test
  void anonymousIsRedirectedToLogin() throws Exception {
    mockMvc.perform(get("/secrets/new"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/login"));
  }

  @Test
  void loginPageIsPublic() throws Exception {
    mockMvc.perform(get("/login"))
        .andExpect(status().isOk());
  }

  @Test
  void standardUserCanLogIn() throws Exception {
    MvcResult result = login("test.user.1", "test.user.1");

    assertThat(result.getResponse().getStatus()).isEqualTo(302);
    assertThat(result.getResponse().getRedirectedUrl()).doesNotContain("error");
    assertThat(securityContextOf(result)).isNotNull();
    assertThat(securityContextOf(result).getAuthentication().getName()).isEqualTo("test.user.1");
    assertThat(securityContextOf(result).getAuthentication().getAuthorities())
        .extracting(Object::toString)
        .contains("ROLE_STANDARD");
  }

  @Test
  void userWithoutRoleGets403OnProtectedRoute() throws Exception {
    MvcResult result = login("test.user.3", "test.user.3");
    assertThat(result.getResponse().getRedirectedUrl()).doesNotContain("error");

    mockMvc.perform(get("/secrets/new").session((MockHttpSession) result.getRequest().getSession()))
        .andExpect(status().isForbidden());
  }

  @Test
  void wrongPasswordRejected() throws Exception {
    mockMvc.perform(post("/login").with(csrf())
            .param("username", "test.user.1")
            .param("password", "wrong"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/login?error"));
  }

  @Test
  void disabledUserRejected() throws Exception {
    jdbcTemplate.update("update users set enabled = false where username = ?", "test.user.2");
    try {
      mockMvc.perform(post("/login").with(csrf())
              .param("username", "test.user.2")
              .param("password", "test.user.2"))
          .andExpect(status().isFound())
          .andExpect(redirectedUrl("/login?error"));
    } finally {
      jdbcTemplate.update("update users set enabled = true where username = ?", "test.user.2");
    }
  }

  @Test
  void errorPageShowsMessageAndLogoutForForbidden() throws Exception {
    MvcResult result = login("test.user.1", "test.user.1");

    String html = mockMvc.perform(get("/error")
            .accept(org.springframework.http.MediaType.TEXT_HTML)
            .requestAttr("jakarta.servlet.error.status_code", 403)
            .session((MockHttpSession) result.getRequest().getSession()))
        .andReturn().getResponse().getContentAsString();

    assertThat(html).contains("not allowed to access").contains("Error 403");
    assertThat(html).containsPattern("<form[^>]*action=\"/logout\"[^>]*method=\"post\"");
    assertThat(html).contains("Log out").contains("name=\"_csrf\"");
  }

  @Test
  void errorPageShowsGenericMessageForServerError() throws Exception {
    String html = mockMvc.perform(get("/error")
            .accept(org.springframework.http.MediaType.TEXT_HTML)
            .requestAttr("jakarta.servlet.error.status_code", 500))
        .andReturn().getResponse().getContentAsString();

    assertThat(html).contains("unexpected error").contains("Error 500");
    assertThat(html).contains("Log out");
  }

  @Test
  void swaggerStillPublic() throws Exception {
    mockMvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk());
  }

  private MvcResult login(String username, String password) throws Exception {
    return mockMvc.perform(post("/login").with(csrf())
            .param("username", username)
            .param("password", password))
        .andReturn();
  }

  private org.springframework.security.core.context.SecurityContext securityContextOf(
      MvcResult result) {
    HttpSession session = result.getRequest().getSession(false);
    assertThat(session).isNotNull();
    return (org.springframework.security.core.context.SecurityContext) session.getAttribute(
        HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
  }

}
