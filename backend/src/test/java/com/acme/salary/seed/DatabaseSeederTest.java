package com.acme.salary.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.acme.salary.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class DatabaseSeederTest extends ApiTestBase {

  @Autowired DatabaseSeeder seeder;

  @Test
  void seedsAndResets() throws Exception {
    assertThat(seeder.isEmpty()).isTrue();
    seeder.seed(300, 3, false);
    seeder.seed(200, 3, true); // reset => replaces, not appends
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM employees", Integer.class)).isEqualTo(200);
    assertThat(
            jdbc.queryForObject(
                "SELECT COUNT(DISTINCT employee_id) FROM salary_history", Integer.class))
        .isEqualTo(200);
    assertThat(seeder.isEmpty()).isFalse();
  }

  @Test
  void seededDataIsReadableThroughTheApi() throws Exception {
    seeder.seed(50, 3, false);
    mvc.perform(get("/api/employees/1"))
        .andExpect(jsonPath("$.employee_code").value("ACME-000001"));
    mvc.perform(get("/api/insights/overview")).andExpect(jsonPath("$.headcount").value(50));
  }

  @Test
  void employeesCreatedAfterSeedingGetTheNextId() throws Exception {
    createEmployee(); // advance the AUTOINCREMENT counter first
    createEmployee();
    seeder.seed(10, 3, true); // reset must also reset the counter
    assertThat(createEmployee().get("employee_code").asText()).isEqualTo("ACME-000011");
  }
}
