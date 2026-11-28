package by.alromos.java.advanced.security.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import by.alromos.java.advanced.security.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class LoginLogoutTests {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void loginPageIsPublic() throws Exception {
    mockMvc.perform(get("/login"))
        .andExpect(status().isOk())
        .andExpect(view().name("login"));
  }

  @Test
  void browserIsRedirectedToLoginPage() throws Exception {
    mockMvc.perform(get("/api/info").accept(MediaType.TEXT_HTML))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
  }

  @Test
  void validCredentialsAuthenticateUser() throws Exception {
    mockMvc.perform(
            post("/login")
                .param("username", "test.user.1@example.org")
                .param("password", "test.user.1")
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/logout"))
        .andExpect(authenticated().withUsername("test.user.1@example.org"));
  }

  @Test
  void wrongPasswordRedirectsToLoginWithError() throws Exception {
    mockMvc.perform(
            post("/login")
                .param("username", "test.user.1@example.org")
                .param("password", "wrong")
                .with(csrf())
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login?error"))
        .andExpect(unauthenticated());
  }

  @Test
  void userIsBlockedAfterThreeFailedLogins() throws Exception {
    for (int i = 0; i < 3; i++) {
      login("lockout.user@example.org", "wrong")
          .andExpect(redirectedUrl("/login?error"));
    }

    login("lockout.user@example.org", "lockout.user")
        .andExpect(redirectedUrl("/login?locked"))
        .andExpect(unauthenticated());
  }

  @Test
  void unknownUserIsBlockedTheSameWay() throws Exception {
    for (int i = 0; i < 3; i++) {
      login("nobody@example.org", "wrong")
          .andExpect(redirectedUrl("/login?error"));
    }

    login("nobody@example.org", "wrong")
        .andExpect(redirectedUrl("/login?locked"));
  }

  @Test
  void loginPageShowsErrorMessageAfterFailedLogin() throws Exception {
    String redirect = login("error.page.user@example.org", "wrong")
        .andReturn().getResponse().getRedirectedUrl();

    mockMvc.perform(get(redirect))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Invalid username or password.")));
  }

  @Test
  void loginPageShowsLockedMessage() throws Exception {
    mockMvc.perform(get("/login?locked"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Too many failed attempts")));
  }

  @Test
  void logoutPageRequiresAuthentication() throws Exception {
    mockMvc.perform(get("/logout").accept(MediaType.TEXT_HTML))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
  }

  @Test
  void logoutPageIsShownToAuthenticatedUser() throws Exception {
    mockMvc.perform(get("/logout").with(user("test.user.1@example.org")))
        .andExpect(status().isOk())
        .andExpect(view().name("logout"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("action=\"/logout\"")));
  }

  @Test
  void logoutRedirectsToLoginPage() throws Exception {
    mockMvc.perform(post("/logout").accept(MediaType.TEXT_HTML).with(user("test.user.1@example.org")).with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login?logout"))
        .andExpect(unauthenticated());
  }

  private ResultActions login(String username, String password) throws Exception {
    return mockMvc.perform(
        post("/login")
            .param("username", username)
            .param("password", password)
            .with(csrf())
    );
  }

}
