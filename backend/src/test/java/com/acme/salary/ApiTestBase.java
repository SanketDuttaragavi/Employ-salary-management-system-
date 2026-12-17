package com.acme.salary;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Full-stack API tests: real Spring context, real SQLite (a temp file, same engine as production),
 * cleaned before every test so tests are isolated and order-independent. The context is shared by
 * all subclasses, so it starts once per run.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class ApiTestBase {

  private static final Path DB = tempDb();
  private static final AtomicInteger SEQ = new AtomicInteger();

  @DynamicPropertySource
  static void props(DynamicPropertyRegistry r) {
    r.add("spring.datasource.url", () -> "jdbc:sqlite:" + DB + "?foreign_keys=on");
    r.add("app.seed.mode", () -> "never");
  }

  @Autowired protected MockMvc mvc;
  @Autowired protected ObjectMapper json;
  @Autowired protected JdbcTemplate jdbc;

  @BeforeEach
  void cleanDatabase() {
    jdbc.update("DELETE FROM salary_history");
    jdbc.update("DELETE FROM employees");
  }

  /** A valid create-employee payload (snake_case, as the client sends it) with overrides. */
  protected static Map<String, Object> payload(Object... overrides) {
    int n = SEQ.incrementAndGet();
    Map<String, Object> body = new HashMap<>();
    body.put("full_name", "Test Person " + n);
    body.put("email", "person" + n + "@acme.test");
    body.put("job_title", "Software Engineer");
    body.put("department", "Engineering");
    body.put("country", "US");
    body.put("salary", 100_000);
    body.put("hire_date", "2022-01-10");
    for (int i = 0; i < overrides.length; i += 2) {
      body.put((String) overrides[i], overrides[i + 1]);
    }
    return body;
  }

  protected ResultActions postJson(String url, Object body) throws Exception {
    return mvc.perform(
        post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
  }

  protected JsonNode createEmployee(Object... overrides) throws Exception {
    return body(postJson("/api/employees", payload(overrides)).andExpect(status().isCreated()));
  }

  protected JsonNode body(ResultActions result) throws Exception {
    return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
  }

  private static Path tempDb() {
    try {
      Path p = Files.createTempFile("salary-test-", ".db");
      p.toFile().deleteOnExit();
      return p;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
