package com.acme.salary.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.acme.salary.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Startup seeding decides whether a restart keeps data, so each mode is pinned down. */
class SeedOnStartupTest extends ApiTestBase {

  @Autowired DatabaseSeeder seeder;

  private void runWith(String mode, int count) {
    new SeedOnStartup(seeder, new SeedProperties(mode, count, 1)).run(null);
  }

  private int employees() {
    return jdbc.queryForObject("SELECT COUNT(*) FROM employees", Integer.class);
  }

  @Test
  void ifEmptySeedsAFreshDatabaseButNeverOverwrites() {
    runWith("if-empty", 20);
    assertThat(employees()).isEqualTo(20);
    runWith("if-empty", 50); // restart: data is kept
    assertThat(employees()).isEqualTo(20);
  }

  @Test
  void resetReplacesEverything() {
    runWith("if-empty", 20);
    runWith("reset", 5);
    assertThat(employees()).isEqualTo(5);
  }

  @Test
  void neverDoesNothing() {
    runWith("never", 20);
    assertThat(employees()).isZero();
  }

  @Test
  void rejectsUnknownMode() {
    assertThatThrownBy(() -> runWith("sometimes", 1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("if-empty, reset or never");
  }
}
