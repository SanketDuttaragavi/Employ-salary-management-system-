package com.acme.salary.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.salary.domain.Currencies;
import com.acme.salary.seed.SeedGenerator.SeedData;
import com.acme.salary.seed.SeedGenerator.SeedEmployee;
import com.acme.salary.seed.SeedGenerator.SeedHistory;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SeedGeneratorTest {

  private static SeedData data;

  @BeforeAll
  static void generate() {
    data = SeedGenerator.generate(2_000, 7);
  }

  @Test
  void isDeterministic() {
    assertThat(SeedGenerator.generate(50, 1)).isEqualTo(SeedGenerator.generate(50, 1));
    assertThat(SeedGenerator.generate(50, 1)).isNotEqualTo(SeedGenerator.generate(50, 2));
  }

  @Test
  void generatesRequestedCountWithUniqueIdentifiers() {
    assertThat(data.employees()).hasSize(2_000);
    assertThat(data.employees().stream().map(SeedEmployee::email).distinct()).hasSize(2_000);
    assertThat(data.employees().stream().map(SeedEmployee::employeeCode).distinct()).hasSize(2_000);
  }

  @Test
  void currencyMatchesCountryAndValuesAreSane() {
    assertThat(data.employees())
        .allSatisfy(
            e -> {
              assertThat(e.currency()).isEqualTo(Currencies.currencyFor(e.country()));
              assertThat(e.salary()).isPositive();
              assertThat(e.hireDate()).isBeforeOrEqualTo(SeedGenerator.REFERENCE_DATE);
            });
  }

  @Test
  void coversEveryCountry() {
    assertThat(data.employees().stream().map(SeedEmployee::country).distinct())
        .hasSameSizeAs(Currencies.all());
  }

  @Test
  void historyIsChronologicalAndEndsAtCurrentSalary() {
    Map<Long, List<SeedHistory>> byEmployee =
        data.history().stream().collect(Collectors.groupingBy(SeedHistory::employeeId));
    for (SeedEmployee e : data.employees()) {
      List<SeedHistory> events = byEmployee.get(e.id());
      assertThat(events.getFirst().reason()).isEqualTo("Initial salary");
      assertThat(events.getFirst().effectiveDate()).isEqualTo(e.hireDate());
      assertThat(events.getLast().salary()).isEqualTo(e.salary());
      List<LocalDate> dates = events.stream().map(SeedHistory::effectiveDate).toList();
      assertThat(dates).isSorted();
    }
  }

  @Test
  void salariesAreRoundedToHumanGranularity() {
    assertThat(SeedGenerator.roundSalary(123_456, Currencies.get("US"))).isEqualTo(123_000);
    assertThat(SeedGenerator.roundSalary(2_345_678, Currencies.get("IN"))).isEqualTo(2_300_000);
  }
}
