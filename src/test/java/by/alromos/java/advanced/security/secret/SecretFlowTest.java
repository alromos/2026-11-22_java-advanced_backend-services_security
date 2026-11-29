package by.alromos.java.advanced.security.secret;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import by.alromos.java.advanced.security.TestcontainersConfiguration;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecretFlowTest {

  private static final Pattern LINK = Pattern.compile("http://localhost/secrets/([A-Za-z0-9_-]{43})");

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private StringRedisTemplate redis;

  @Test
  void createThenOpenOnceThenGone() throws Exception {
    MockHttpSession session = login("test.user.1");

    MvcResult created = create(session, "hello");
    assertThat(created.getResponse().getStatus()).isEqualTo(200);
    String createdHtml = created.getResponse().getContentAsString();
    assertThat(createdHtml).contains("/secrets/").contains("works only once");
    String token = tokenFrom(created);
    // The link is selectable text, not a clickable anchor (clicking would burn the secret).
    assertThat(createdHtml).contains("http://localhost/secrets/" + token);
    assertThat(createdHtml).doesNotContainPattern("<a[^>]*href=\"[^\"]*/secrets/" + token);
    assertThat(createdHtml).contains("<a href=\"/secrets/new\"");
    assertThat(redis.hasKey("secret:" + token)).isTrue();

    MockHttpServletResponse first = open(session, token);
    assertThat(first.getStatus()).isEqualTo(200);
    assertThat(first.getContentAsString()).contains("hello").contains("has now been deleted");

    MockHttpServletResponse second = open(session, token);
    assertThat(second.getStatus()).isEqualTo(404);
    assertThat(second.getContentAsString()).doesNotContain("hello");
    assertThat(redis.hasKey("secret:" + token)).isFalse();
  }

  @Test
  void everyPageOffersLogout() throws Exception {
    MockHttpSession session = login("test.user.1");
    MvcResult created = create(session, "pages");
    String token = tokenFrom(created);

    List<String> pages = List.of(
        mockMvc.perform(get("/secrets/new").session(session)).andReturn().getResponse()
            .getContentAsString(),
        created.getResponse().getContentAsString(),
        open(session, token).getContentAsString(),
        open(session, token).getContentAsString());

    for (String html : pages) {
      assertThat(html).containsPattern("<form[^>]*action=\"/logout\"[^>]*method=\"post\"");
      assertThat(html).contains("Log out").contains("name=\"_csrf\"");
    }
  }

  @Test
  void logoutEndsSessionAndRequiresLoginAgain() throws Exception {
    MockHttpSession session = login("test.user.1");
    assertThat(mockMvc.perform(get("/secrets/new").session(session)).andReturn().getResponse()
        .getStatus()).isEqualTo(200);

    MockHttpServletResponse logout = mockMvc.perform(post("/logout").with(csrf()).session(session))
        .andReturn().getResponse();

    assertThat(logout.getStatus()).isEqualTo(302);
    assertThat(logout.getRedirectedUrl()).endsWith("/login?logout");
    assertThat(session.isInvalid()).isTrue();
    MockHttpServletResponse after = mockMvc.perform(get("/secrets/new").session(session))
        .andReturn().getResponse();
    assertThat(after.getStatus()).isEqualTo(302);
    assertThat(after.getRedirectedUrl()).endsWith("/login");
    String loginPage = mockMvc.perform(get("/login?logout")).andReturn().getResponse()
        .getContentAsString();
    assertThat(loginPage).contains("You have been logged out.");
  }

  @Test
  void rootRedirectsToSecretFormAfterLogin() throws Exception {
    MockHttpServletResponse anonymous = mockMvc.perform(get("/")).andReturn().getResponse();
    assertThat(anonymous.getStatus()).isEqualTo(302);
    assertThat(anonymous.getRedirectedUrl()).endsWith("/login");

    MockHttpServletResponse loggedIn = mockMvc.perform(get("/").session(login("test.user.1")))
        .andReturn().getResponse();
    assertThat(loggedIn.getStatus()).isEqualTo(302);
    assertThat(loggedIn.getRedirectedUrl()).isEqualTo("/secrets/new");
  }

  @Test
  void anotherStandardUserCanOpen() throws Exception {
    String token = tokenFrom(create(login("test.user.1"), "shared with user 2"));

    MockHttpServletResponse response = open(login("test.user.2"), token);

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(response.getContentAsString()).contains("shared with user 2");
  }

  @Test
  void anonymousOpenRedirectsToLoginAndKeepsSecret() throws Exception {
    String token = tokenFrom(create(login("test.user.1"), "keep me"));

    MockHttpServletResponse response = mockMvc.perform(get("/secrets/{token}", token))
        .andReturn().getResponse();

    assertThat(response.getStatus()).isEqualTo(302);
    assertThat(response.getRedirectedUrl()).endsWith("/login");
    assertThat(redis.hasKey("secret:" + token)).isTrue();
  }

  @Test
  void afterLoginReturnsToLinkAndShowsSecret() throws Exception {
    String token = tokenFrom(create(login("test.user.1"), "after login"));

    // Anonymous visit: Spring Security saves the request in the session and redirects to login.
    MvcResult anonymous = mockMvc.perform(get("/secrets/{token}", token)).andReturn();
    assertThat(anonymous.getResponse().getStatus()).isEqualTo(302);
    MockHttpSession session = (MockHttpSession) anonymous.getRequest().getSession();
    assertThat(redis.hasKey("secret:" + token)).isTrue();

    // Login in the same session: redirect goes back to the saved link, still not consumed.
    MvcResult loggedIn = mockMvc.perform(post("/login").with(csrf()).session(session)
            .param("username", "test.user.2")
            .param("password", "test.user.2"))
        .andReturn();
    assertThat(loggedIn.getResponse().getStatus()).isEqualTo(302);
    String redirect = loggedIn.getResponse().getRedirectedUrl();
    assertThat(redirect).contains("/secrets/" + token);
    assertThat(redis.hasKey("secret:" + token)).isTrue();

    MockHttpSession loggedInSession = (MockHttpSession) loggedIn.getRequest().getSession();
    MockHttpServletResponse shown = mockMvc.perform(get(URI.create(redirect)).session(loggedInSession))
        .andReturn().getResponse();
    assertThat(shown.getStatus()).isEqualTo(200);
    assertThat(shown.getContentAsString()).contains("after login");
    assertThat(redis.hasKey("secret:" + token)).isFalse();

    assertThat(open(loggedInSession, token).getStatus()).isEqualTo(404);
  }

  @Test
  void userWithoutRoleGets403AndSecretSurvives() throws Exception {
    String token = tokenFrom(create(login("test.user.1"), "untouched"));
    MockHttpSession noRole = login("test.user.3");
    Set<String> before = secretKeys();

    assertThat(mockMvc.perform(get("/secrets/new").session(noRole)).andReturn()
        .getResponse().getStatus()).isEqualTo(403);
    assertThat(mockMvc.perform(post("/secrets").with(csrf()).session(noRole).param("text", "x"))
        .andReturn().getResponse().getStatus()).isEqualTo(403);
    assertThat(open(noRole, token).getStatus()).isEqualTo(403);

    assertThat(redis.hasKey("secret:" + token)).isTrue();
    assertThat(secretKeys()).isEqualTo(before);
  }

  @Test
  void htmlAndNewlinesAreEscapedAndPreserved() throws Exception {
    MockHttpSession session = login("test.user.1");
    String token = tokenFrom(create(session, "<script>alert(1)</script>\nline2"));

    String html = open(session, token).getContentAsString();

    assertThat(html).contains("&lt;script&gt;alert(1)&lt;/script&gt;\nline2");
    assertThat(html).doesNotContain("<script");
    // The pre-wrap style must sit on the very element that holds the secret text.
    assertThat(html).containsPattern(
        "(?s)<div class=\"secret\"[^>]*>&lt;script&gt;alert\\(1\\)&lt;/script&gt;\nline2</div>");
    assertThat(html).containsPattern("(?s)\\.secret\\s*\\{[^}]*white-space:\\s*pre-wrap");
    assertThat(html.split("white-space", -1)).as("pre-wrap declared once").hasSize(2);
  }

  @Test
  void headRequestDoesNotConsumeSecret() throws Exception {
    MockHttpSession session = login("test.user.1");
    String token = tokenFrom(create(session, "head-safe"));

    MockHttpServletResponse head = mockMvc.perform(head("/secrets/{token}", token).session(session))
        .andReturn().getResponse();

    assertThat(head.getStatus()).isEqualTo(405);
    assertThat(head.getHeader("Allow")).isEqualTo("GET");
    assertThat(redis.hasKey("secret:" + token)).isTrue();
    MockHttpServletResponse shown = open(session, token);
    assertThat(shown.getStatus()).isEqualTo(200);
    assertThat(shown.getContentAsString()).contains("head-safe");
    assertThat(open(session, token).getStatus()).isEqualTo(404);
  }

  @Test
  void prefetchRequestsDoNotConsumeSecret() throws Exception {
    MockHttpSession session = login("test.user.1");
    String token = tokenFrom(create(session, "prefetch-safe"));

    for (String header : List.of("Sec-Purpose", "Purpose")) {
      MockHttpServletResponse response = mockMvc.perform(
              get("/secrets/{token}", token).session(session).header(header, "prefetch"))
          .andReturn().getResponse();
      assertThat(response.getStatus()).as(header).isEqualTo(503);
      assertThat(response.getContentAsString()).doesNotContain("prefetch-safe");
      assertThat(redis.hasKey("secret:" + token)).as(header).isTrue();
    }
    MockHttpServletResponse prerender = mockMvc.perform(
            get("/secrets/{token}", token).session(session).header("Sec-Purpose", "prefetch;prerender"))
        .andReturn().getResponse();
    assertThat(prerender.getStatus()).isEqualTo(503);
    assertThat(redis.hasKey("secret:" + token)).isTrue();

    MockHttpServletResponse shown = open(session, token);
    assertThat(shown.getStatus()).isEqualTo(200);
    assertThat(shown.getContentAsString()).contains("prefetch-safe");
    assertThat(open(session, token).getStatus()).isEqualTo(404);
  }

  @Test
  void appPagesSendNoReferrerPolicy() throws Exception {
    MockHttpSession session = login("test.user.1");
    String token = tokenFrom(create(session, "referrer"));

    assertThat(mockMvc.perform(get("/secrets/new").session(session)).andReturn().getResponse()
        .getHeader("Referrer-Policy")).isEqualTo("no-referrer");
    assertThat(open(session, token).getHeader("Referrer-Policy")).isEqualTo("no-referrer");
  }

  @Test
  void lengthBoundaries() throws Exception {
    MockHttpSession session = login("test.user.1");

    MvcResult max = create(session, "a".repeat(10_000));
    assertThat(max.getResponse().getStatus()).isEqualTo(200);
    String token = tokenFrom(max);
    assertThat(redis.hasKey("secret:" + token)).isTrue();

    Set<String> before = secretKeys();
    for (String invalid : List.of("a".repeat(10_001), "   \n\t ", "")) {
      MockHttpServletResponse response = create(session, invalid).getResponse();
      assertThat(response.getStatus()).isEqualTo(400);
      assertThat(response.getContentAsString()).contains("error").doesNotContain("/secrets/");
    }
    assertThat(secretKeys()).isEqualTo(before);
  }

  @Test
  void postWithoutCsrfTokenRejected() throws Exception {
    MockHttpSession session = login("test.user.1");
    Set<String> before = secretKeys();

    MockHttpServletResponse response = mockMvc.perform(
            post("/secrets").session(session).param("text", "no csrf"))
        .andReturn().getResponse();

    assertThat(response.getStatus()).isEqualTo(403);
    assertThat(secretKeys()).isEqualTo(before);
  }

  @Test
  void garbageTokenGives404Page() throws Exception {
    MockHttpSession session = login("test.user.1");

    for (String token : List.of("nope", "a*b", "a".repeat(5_000))) {
      MockHttpServletResponse response = open(session, token);
      assertThat(response.getStatus()).as("token %s", token.length() > 50 ? "long" : token)
          .isEqualTo(404);
      assertThat(response.getContentAsString()).contains("not found");
    }

    // An encoded NUL is rejected by StrictHttpFirewall before the controller: 4xx, never 5xx.
    int nul = mockMvc.perform(get(URI.create("/secrets/%00")).session(session)).andReturn()
        .getResponse().getStatus();
    assertThat(nul).isEqualTo(400);
  }

  @Test
  void viewAndCreatedPagesAreNoStore() throws Exception {
    MockHttpSession session = login("test.user.1");

    MvcResult created = create(session, "cache me not");
    assertThat(created.getResponse().getHeaders("Cache-Control").toString()).contains("no-store");

    MockHttpServletResponse view = open(session, tokenFrom(created));
    assertThat(view.getStatus()).isEqualTo(200);
    assertThat(view.getHeaders("Cache-Control").toString()).contains("no-store");
  }

  @Test
  void concurrentOpenOverHttpHasOneWinner() throws Exception {
    String token = tokenFrom(create(login("test.user.1"), "race"));
    int callers = 16;
    ExecutorService executor = Executors.newFixedThreadPool(callers);
    CountDownLatch ready = new CountDownLatch(callers);
    CountDownLatch go = new CountDownLatch(1);
    try {
      List<Future<Integer>> results = new ArrayList<>();
      for (int i = 0; i < callers; i++) {
        results.add(executor.submit(() -> {
          ready.countDown();
          go.await(10, TimeUnit.SECONDS);
          return mockMvc.perform(get("/secrets/{token}", token)
                  .with(user("test.user.1").roles("STANDARD")))
              .andReturn().getResponse().getStatus();
        }));
      }
      assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
      go.countDown();

      int ok = 0;
      int notFound = 0;
      for (Future<Integer> result : results) {
        int status = result.get(30, TimeUnit.SECONDS);
        if (status == 200) {
          ok++;
        } else if (status == 404) {
          notFound++;
        }
      }
      assertThat(ok).isEqualTo(1);
      assertThat(notFound).isEqualTo(callers - 1);
    } finally {
      executor.shutdownNow();
    }
    assertThat(redis.hasKey("secret:" + token)).isFalse();
  }

  private MockHttpSession login(String username) throws Exception {
    MvcResult result = mockMvc.perform(post("/login").with(csrf())
            .param("username", username)
            .param("password", username))
        .andReturn();
    assertThat(result.getResponse().getStatus()).isEqualTo(302);
    assertThat(result.getResponse().getRedirectedUrl()).doesNotContain("error");
    return (MockHttpSession) result.getRequest().getSession();
  }

  private MvcResult create(MockHttpSession session, String text) throws Exception {
    return mockMvc.perform(post("/secrets").with(csrf()).session(session).param("text", text))
        .andReturn();
  }

  private MockHttpServletResponse open(MockHttpSession session, String token) throws Exception {
    return mockMvc.perform(get("/secrets/{token}", token).session(session))
        .andReturn().getResponse();
  }

  private String tokenFrom(MvcResult created) throws Exception {
    Matcher matcher = LINK.matcher(created.getResponse().getContentAsString());
    assertThat(matcher.find()).as("absolute link in created page").isTrue();
    return matcher.group(1);
  }

  private Set<String> secretKeys() {
    Set<String> keys = redis.keys("secret:*");
    return keys == null ? Set.of() : keys;
  }

}
