package com.acme.salary.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.salary.ApiTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class EmployeeApiTest extends ApiTestBase {

  private ResultActions patchJson(long id, Object body) throws Exception {
    return mvc.perform(
        patch("/api/employees/" + id)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(body)));
  }

  private JsonNode history(long id) throws Exception {
    return body(
        mvc.perform(get("/api/employees/" + id + "/salary-history")).andExpect(status().isOk()));
  }

  private List<Long> ids(JsonNode page) {
    return StreamSupport.stream(page.get("items").spliterator(), false)
        .map(n -> n.get("id").asLong())
        .toList();
  }

  private JsonNode list(String query) throws Exception {
    // URI (not a String template) so the already-encoded query is sent as-is.
    return body(mvc.perform(get(URI.create("/api/employees?" + query))).andExpect(status().isOk()));
  }

  @Nested
  class Create {
    @Test
    void generatesCodeAndDerivesCurrencyFromCountry() throws Exception {
      JsonNode e = createEmployee("country", "IN", "salary", 2_400_000);
      assertThat(e.get("employee_code").asText())
          .isEqualTo("ACME-%06d".formatted(e.get("id").asLong()));
      assertThat(e.get("currency").asText()).isEqualTo("INR");
      assertThat(e.get("salary_usd").asLong()).isEqualTo(28_800);
    }

    @Test
    void recordsInitialSalaryInHistory() throws Exception {
      JsonNode e = createEmployee("salary", 90_000, "hire_date", "2021-03-01");
      JsonNode h = history(e.get("id").asLong());
      assertThat(h).hasSize(1);
      assertThat(h.get(0).get("salary").asLong()).isEqualTo(90_000);
      assertThat(h.get(0).get("reason").asText()).isEqualTo("Initial salary");
      assertThat(h.get(0).get("effective_date").asText()).isEqualTo("2021-03-01");
    }

    @Test
    void emailIsNormalisedAndMustBeUnique() throws Exception {
      JsonNode e = createEmployee("email", "Jane@Acme.test");
      assertThat(e.get("email").asText()).isEqualTo("jane@acme.test");
      postJson("/api/employees", payload("email", "jane@acme.test"))
          .andExpect(status().isConflict())
          .andExpect(
              jsonPath("$.detail").value("An employee with email jane@acme.test already exists"));
    }

    @Test
    void rejectsUnknownCountryWithFieldError() throws Exception {
      postJson("/api/employees", payload("country", "XX"))
          .andExpect(status().isUnprocessableEntity())
          .andExpect(jsonPath("$.detail[0].loc[1]").value("country"));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -5, 2_000_000_000L})
    void rejectsOutOfRangeSalary(long salary) throws Exception {
      postJson("/api/employees", payload("salary", salary))
          .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsFractionalSalaryInsteadOfTruncating() throws Exception {
      postJson("/api/employees", payload("salary", 100_000.5))
          .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsFutureHireDate() throws Exception {
      postJson("/api/employees", payload("hire_date", "2999-01-01"))
          .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsBlankName() throws Exception {
      postJson("/api/employees", payload("full_name", "  "))
          .andExpect(status().isUnprocessableEntity())
          .andExpect(jsonPath("$.detail[0].loc[1]").value("full_name"));
    }

    @Test
    void rejectsMalformedJson() throws Exception {
      mvc.perform(
              org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                      "/api/employees")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{not json"))
          .andExpect(status().isUnprocessableEntity());
    }
  }

  @Nested
  class ReadAndDelete {
    @Test
    void missingEmployeeIs404() throws Exception {
      mvc.perform(get("/api/employees/999999"))
          .andExpect(status().isNotFound())
          .andExpect(jsonPath("$.detail").value("Employee 999999 not found"));
    }

    @Test
    void deleteRemovesEmployeeAndHistory() throws Exception {
      long id = createEmployee().get("id").asLong();
      mvc.perform(delete("/api/employees/" + id)).andExpect(status().isNoContent());
      mvc.perform(get("/api/employees/" + id)).andExpect(status().isNotFound());
      assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM salary_history", Integer.class))
          .isZero();
    }
  }

  @Nested
  class Update {
    @Test
    void updatesProfileFields() throws Exception {
      long id = createEmployee().get("id").asLong();
      patchJson(id, Map.of("job_title", "Staff Engineer"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.job_title").value("Staff Engineer"));
    }

    @Test
    void salaryCannotChangeThroughProfileUpdate() throws Exception {
      long id = createEmployee().get("id").asLong();
      patchJson(id, Map.of("salary", 1)).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void moveWithinSameCurrencyKeepsSalary() throws Exception {
      long id = createEmployee("country", "DE", "salary", 70_000).get("id").asLong();
      patchJson(id, Map.of("country", "FR"))
          .andExpect(jsonPath("$.country").value("FR"))
          .andExpect(jsonPath("$.salary").value(70_000));
    }

    @Test
    void moveToNewCurrencyRequiresNewSalary() throws Exception {
      long id = createEmployee("country", "US").get("id").asLong();
      JsonNode error =
          body(patchJson(id, Map.of("country", "IN")).andExpect(status().isUnprocessableEntity()));
      assertThat(error.get("detail").asText()).contains("INR");
    }

    @Test
    void relocationRecordsHistory() throws Exception {
      long id = createEmployee("country", "US", "salary", 100_000).get("id").asLong();
      patchJson(id, Map.of("country", "GB", "salary", 80_000))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.currency").value("GBP"))
          .andExpect(jsonPath("$.salary").value(80_000));
      JsonNode latest = history(id).get(0);
      assertThat(latest.get("salary").asLong()).isEqualTo(80_000);
      assertThat(latest.get("currency").asText()).isEqualTo("GBP");
      assertThat(latest.get("reason").asText()).isEqualTo("Relocation to GB");
    }

    @Test
    void emailConflict() throws Exception {
      createEmployee("email", "taken@acme.test");
      long id = createEmployee().get("id").asLong();
      patchJson(id, Map.of("email", "taken@acme.test")).andExpect(status().isConflict());
    }

    @Test
    void rejectsBlankValueForProvidedField() throws Exception {
      long id = createEmployee().get("id").asLong();
      patchJson(id, Map.of("full_name", " ")).andExpect(status().isUnprocessableEntity());
    }
  }

  @Nested
  class SalaryChange {
    private ResultActions change(long id, Object body) throws Exception {
      return postJson("/api/employees/" + id + "/salary", body);
    }

    @Test
    void updatesSalaryAndAppendsHistoryNewestFirst() throws Exception {
      long id = createEmployee("salary", 100_000).get("id").asLong();
      change(
              id,
              Map.of("salary", 110_000, "reason", "Annual review", "effective_date", "2024-04-01"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.salary").value(110_000));
      JsonNode h = history(id);
      assertThat(h.get(0).get("reason").asText()).isEqualTo("Annual review");
      assertThat(h.get(1).get("reason").asText()).isEqualTo("Initial salary");
    }

    @Test
    void requiresReason() throws Exception {
      long id = createEmployee().get("id").asLong();
      change(id, Map.of("salary", 1, "reason", "")).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsUnchangedSalary() throws Exception {
      long id = createEmployee("salary", 100_000).get("id").asLong();
      change(id, Map.of("salary", 100_000, "reason", "x"))
          .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsEffectiveDateBeforeHire() throws Exception {
      long id = createEmployee("hire_date", "2022-01-10").get("id").asLong();
      change(id, Map.of("salary", 120_000, "reason", "x", "effective_date", "2020-01-01"))
          .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void missingEmployeeIs404() throws Exception {
      change(999_999, Map.of("salary", 1, "reason", "x")).andExpect(status().isNotFound());
    }
  }

  @Nested
  class ListEmployees {
    @Test
    void paginatesWithTotal() throws Exception {
      for (int i = 0; i < 7; i++) {
        createEmployee();
      }
      JsonNode page = list("page=2&page_size=3");
      assertThat(page.get("total").asLong()).isEqualTo(7);
      assertThat(page.get("items")).hasSize(3);
      assertThat(page.get("page").asInt()).isEqualTo(2);
      assertThat(page.get("page_size").asInt()).isEqualTo(3);
    }

    @Test
    void searchMatchesNameEmailAndCode() throws Exception {
      JsonNode alice = createEmployee("full_name", "Alice Smith", "email", "alice@acme.test");
      createEmployee("full_name", "Bob Jones", "email", "bob@acme.test");
      long aliceId = alice.get("id").asLong();
      for (String term : List.of("alice", "ALICE%40", alice.get("employee_code").asText())) {
        assertThat(ids(list("search=" + term))).as(term).containsExactly(aliceId);
      }
    }

    @Test
    void filtersCombine() throws Exception {
      long target =
          createEmployee("country", "IN", "department", "Sales", "job_title", "Account Executive")
              .get("id")
              .asLong();
      createEmployee("country", "IN", "department", "Engineering");
      createEmployee("country", "US", "department", "Sales", "job_title", "Account Executive");
      assertThat(ids(list("country=in&department=Sales&job_title=Account%20Executive")))
          .containsExactly(target);
    }

    @Test
    void sortBySalaryUsdComparesAcrossCurrencies() throws Exception {
      long inr = createEmployee("country", "IN", "salary", 5_000_000).get("id").asLong(); // $60k
      long usd = createEmployee("country", "US", "salary", 70_000).get("id").asLong();
      assertThat(ids(list("sort=salary_usd&order=desc"))).containsExactly(usd, inr);
      assertThat(ids(list("sort=salary&order=desc"))).containsExactly(inr, usd); // raw amount
    }

    @Test
    void sortsByNameAscendingByDefault() throws Exception {
      long b = createEmployee("full_name", "Bea").get("id").asLong();
      long a = createEmployee("full_name", "Abe").get("id").asLong();
      assertThat(ids(list(""))).containsExactly(a, b);
    }

    @Test
    void rejectsUnknownSortField() throws Exception {
      mvc.perform(get("/api/employees?sort=password")).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsUnknownOrder() throws Exception {
      mvc.perform(get("/api/employees?order=sideways")).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void capsPageSize() throws Exception {
      mvc.perform(get("/api/employees?page_size=10000"))
          .andExpect(status().isUnprocessableEntity())
          .andExpect(jsonPath("$.detail[0].loc[1]").value("page_size"));
    }

    @Test
    void rejectsNonNumericPage() throws Exception {
      mvc.perform(get("/api/employees?page=abc")).andExpect(status().isUnprocessableEntity());
    }
  }

  @Test
  void metaListsCountriesAndExistingValues() throws Exception {
    createEmployee("department", "Finance", "job_title", "Accountant");
    mvc.perform(get("/api/meta"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.countries.length()").value(12))
        .andExpect(jsonPath("$.countries[?(@.code == 'IN')].currency").value("INR"))
        .andExpect(jsonPath("$.countries[?(@.code == 'IN')].usd_per_unit").value(0.012))
        .andExpect(jsonPath("$.departments", contains("Finance")))
        .andExpect(jsonPath("$.job_titles", contains("Accountant")))
        .andExpect(jsonPath("$.fx_rates_as_of").value("2026-12-01"));
  }

  @Test
  void healthAndUnknownApiRoute() throws Exception {
    mvc.perform(get("/api/health")).andExpect(jsonPath("$.status").value("ok"));
    mvc.perform(get("/api/nope")).andExpect(status().isNotFound());
  }
}
