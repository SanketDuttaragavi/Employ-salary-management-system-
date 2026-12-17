package com.acme.salary.insights;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.salary.ApiTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Insight endpoints checked against a small hand-computed dataset. */
class InsightsApiTest extends ApiTestBase {

  private JsonNode getJson(String url) throws Exception {
    return body(mvc.perform(get(url)).andExpect(status().isOk()));
  }

  private static List<String> keys(JsonNode array, String field) {
    List<String> out = new ArrayList<>();
    array.forEach(n -> out.add(n.get(field).asText()));
    return out;
  }

  private void seedOrg() throws Exception {
    // US: 100k, 120k, 200k USD | IN: 2.4M, 3.6M INR (= 28.8k, 43.2k USD)
    createEmployee(
        "country", "US", "salary", 100_000, "job_title", "Engineer", "department", "Eng");
    createEmployee(
        "country", "US", "salary", 120_000, "job_title", "Engineer", "department", "Eng");
    createEmployee(
        "country", "US", "salary", 200_000, "job_title", "Manager", "department", "Sales");
    createEmployee(
        "country", "IN", "salary", 2_400_000, "job_title", "Engineer", "department", "Eng");
    createEmployee(
        "country", "IN", "salary", 3_600_000, "job_title", "Engineer", "department", "Eng");
  }

  @Test
  void overviewOfEmptyOrg() throws Exception {
    JsonNode o = getJson("/api/insights/overview");
    assertThat(o.get("headcount").asInt()).isZero();
    assertThat(o.get("salary_usd").get("median").isNull()).isTrue();
  }

  @Test
  void unknownCountryIs422() throws Exception {
    mvc.perform(get("/api/insights/by-job-title?country=XX"))
        .andExpect(status().isUnprocessableEntity());
  }

  @Nested
  class WithOrg {
    @BeforeEach
    void seed() throws Exception {
      seedOrg();
    }

    @Test
    void overview() throws Exception {
      JsonNode o = getJson("/api/insights/overview");
      assertThat(o.get("headcount").asInt()).isEqualTo(5);
      assertThat(o.get("countries").asInt()).isEqualTo(2);
      assertThat(o.get("departments").asInt()).isEqualTo(2);
      assertThat(o.get("job_titles").asInt()).isEqualTo(2);
      assertThat(o.get("total_payroll_usd").asDouble()).isCloseTo(492_000, within(0.01));
      assertThat(o.get("salary_usd").get("median").asDouble()).isCloseTo(100_000, within(0.01));
      assertThat(o.get("salary_usd").get("mean").asDouble()).isCloseTo(98_400, within(0.01));
      assertThat(o.get("fx_rates_as_of").asText()).isEqualTo("2026-12-01");
    }

    @Test
    void byCountryReportsLocalAndUsdLargestFirst() throws Exception {
      JsonNode rows = getJson("/api/insights/by-country");
      assertThat(keys(rows, "country")).containsExactly("US", "IN");
      JsonNode india = rows.get(1);
      assertThat(india.get("currency").asText()).isEqualTo("INR");
      assertThat(india.get("country_name").asText()).isEqualTo("India");
      assertThat(india.get("local").get("median").asDouble()).isEqualTo(3_000_000);
      assertThat(india.get("usd").get("median").asDouble()).isCloseTo(36_000, within(0.01));
      assertThat(rows.get(0).get("local").get("headcount").asInt()).isEqualTo(3);
    }

    @Test
    void byJobTitleWithinCountryUsesLocalCurrency() throws Exception {
      JsonNode rows = getJson("/api/insights/by-job-title?country=in");
      assertThat(rows).hasSize(1);
      JsonNode engineer = rows.get(0);
      assertThat(engineer.get("key").asText()).isEqualTo("Engineer");
      assertThat(engineer.get("currency").asText()).isEqualTo("INR");
      JsonNode s = engineer.get("stats");
      assertThat(s.get("headcount").asInt()).isEqualTo(2);
      assertThat(s.get("min").asDouble()).isEqualTo(2_400_000);
      assertThat(s.get("max").asDouble()).isEqualTo(3_600_000);
      assertThat(s.get("mean").asDouble()).isEqualTo(3_000_000);
      assertThat(s.get("median").asDouble()).isEqualTo(3_000_000);
      assertThat(s.get("p25").asDouble()).isEqualTo(2_700_000);
      assertThat(s.get("p75").asDouble()).isEqualTo(3_300_000);
    }

    @Test
    void byJobTitleOrgWideIsUsdAndSortedByMedian() throws Exception {
      JsonNode rows = getJson("/api/insights/by-job-title");
      assertThat(keys(rows, "key")).containsExactly("Manager", "Engineer");
      JsonNode engineer = rows.get(1);
      assertThat(engineer.get("currency").asText()).isEqualTo("USD");
      assertThat(engineer.get("stats").get("headcount").asInt()).isEqualTo(4);
      assertThat(engineer.get("stats").get("median").asDouble())
          .isCloseTo((43_200 + 100_000) / 2.0, within(0.01));
    }

    @Test
    void byDepartment() throws Exception {
      JsonNode rows = getJson("/api/insights/by-department");
      assertThat(keys(rows, "key")).containsExactly("Sales", "Eng");
      assertThat(rows.get(0).get("stats").get("headcount").asInt()).isEqualTo(1);
      assertThat(rows.get(1).get("stats").get("headcount").asInt()).isEqualTo(4);
    }

    @Test
    void distributionBucketsCoverEveryone() throws Exception {
      JsonNode d = getJson("/api/insights/distribution");
      assertThat(d.get("currency").asText()).isEqualTo("USD");
      int total = 0;
      for (JsonNode b : d.get("buckets")) {
        total += b.get("count").asInt();
        assertThat(b.get("upper").asDouble() - b.get("lower").asDouble())
            .isEqualTo(d.get("bucket_size").asDouble());
      }
      assertThat(total).isEqualTo(5);
    }

    @Test
    void distributionForCountryIsLocal() throws Exception {
      JsonNode d = getJson("/api/insights/distribution?country=IN");
      assertThat(d.get("currency").asText()).isEqualTo("INR");
      int total = 0;
      for (JsonNode b : d.get("buckets")) {
        total += b.get("count").asInt();
      }
      assertThat(total).isEqualTo(2);
    }
  }
}
