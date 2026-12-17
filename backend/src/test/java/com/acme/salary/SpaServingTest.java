package com.acme.salary;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Serving the built React app from the same process as the API (the Docker setup). */
class SpaServingTest extends ApiTestBase {

  private static final Path STATIC = staticDir();

  @DynamicPropertySource
  static void staticProps(DynamicPropertyRegistry r) {
    r.add("app.static-dir", STATIC::toString);
  }

  @Test
  void rootForwardsToIndex() throws Exception {
    // MockMvc records forwards rather than following them; the Docker smoke test covers "/".
    mvc.perform(get("/")).andExpect(forwardedUrl("/index.html"));
  }

  @Test
  void servesIndexForClientSideRoutes() throws Exception {
    for (String path : new String[] {"/index.html", "/employees", "/insights"}) {
      mvc.perform(get(path))
          .andExpect(status().isOk())
          .andExpect(content().string(containsString("spa-index")));
    }
  }

  @Test
  void servesStaticAssets() throws Exception {
    mvc.perform(get("/assets/app.js")).andExpect(content().string("console.log('hi')"));
  }

  @Test
  void unknownApiRouteIs404NotIndex() throws Exception {
    mvc.perform(get("/api/nope")).andExpect(status().isNotFound());
  }

  @Test
  void apiStillWorks() throws Exception {
    mvc.perform(get("/api/employees")).andExpect(status().isOk());
  }

  @Test
  void noPathTraversal() throws Exception {
    mvc.perform(get("/../secret.txt"))
        .andExpect(content().string(not(containsString("top-secret"))));
    mvc.perform(get("/%2e%2e/secret.txt"))
        .andExpect(content().string(not(containsString("top-secret"))));
  }

  @Test
  void corsAllowsTheDevServer() throws Exception {
    mvc.perform(get("/api/health").header(HttpHeaders.ORIGIN, "http://localhost:5173"))
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
  }

  private static Path staticDir() {
    try {
      Path dir = Files.createTempDirectory("spa");
      Files.createDirectories(dir.resolve("assets"));
      Files.writeString(dir.resolve("assets/app.js"), "console.log('hi')");
      Files.writeString(dir.resolve("index.html"), "<html>spa-index</html>");
      Files.writeString(dir.getParent().resolve("secret.txt"), "top-secret");
      return dir;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
