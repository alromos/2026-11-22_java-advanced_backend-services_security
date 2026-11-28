package by.alromos.java.advanced.security.controller;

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
class AboutControllerTests {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void permitsAnonymousRequestAndDescribesInfoApi() throws Exception {
    mockMvc.perform(get("/api/about"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.apis[?(@.path == '/api/info')].method").value("GET"))
        .andExpect(jsonPath("$.apis[?(@.path == '/api/info')].authenticationRequired").value(true))
        .andExpect(jsonPath("$.apis[?(@.path == '/api/info')].description").isNotEmpty());
  }

}
