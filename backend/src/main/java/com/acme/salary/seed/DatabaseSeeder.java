package com.acme.salary.seed;

import com.acme.salary.seed.SeedGenerator.SeedData;
import com.acme.salary.seed.SeedGenerator.SeedEmployee;
import com.acme.salary.seed.SeedGenerator.SeedHistory;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Bulk-loads generated data with JDBC batches: one transaction, all-or-nothing, fast. */
@Component
public class DatabaseSeeder {

  private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);
  private static final int BATCH = 1_000;

  private final JdbcTemplate jdbc;

  DatabaseSeeder(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Removes all data and resets SQLite's AUTOINCREMENT counters, so ids (and therefore ACME codes)
   * start again from 1 rather than continuing from the deleted rows.
   */
  public static void deleteAll(JdbcTemplate jdbc) {
    jdbc.update("DELETE FROM salary_history");
    jdbc.update("DELETE FROM employees");
    jdbc.update("DELETE FROM sqlite_sequence WHERE name IN ('employees', 'salary_history')");
  }

  public boolean isEmpty() {
    Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM employees", Integer.class);
    return n == null || n == 0;
  }

  @Transactional
  public int seed(int count, long randomSeed, boolean reset) {
    long started = System.nanoTime();
    if (reset) {
      deleteAll(jdbc);
    }
    SeedData data = SeedGenerator.generate(count, randomSeed);
    String now = Instant.now().toString();
    jdbc.batchUpdate(
        "INSERT INTO employees (id, employee_code, full_name, email, job_title, department,"
            + " country, currency, salary, hire_date, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        data.employees(),
        BATCH,
        (ps, e) -> {
          SeedEmployee x = e;
          ps.setLong(1, x.id());
          ps.setString(2, x.employeeCode());
          ps.setString(3, x.fullName());
          ps.setString(4, x.email());
          ps.setString(5, x.jobTitle());
          ps.setString(6, x.department());
          ps.setString(7, x.country());
          ps.setString(8, x.currency());
          ps.setLong(9, x.salary());
          ps.setString(10, x.hireDate().toString());
          ps.setString(11, now);
          ps.setString(12, now);
        });
    jdbc.batchUpdate(
        "INSERT INTO salary_history (employee_id, salary, currency, effective_date, reason,"
            + " created_at) VALUES (?, ?, ?, ?, ?, ?)",
        data.history(),
        BATCH,
        (ps, h) -> {
          SeedHistory x = h;
          ps.setLong(1, x.employeeId());
          ps.setLong(2, x.salary());
          ps.setString(3, x.currency());
          ps.setString(4, x.effectiveDate().toString());
          ps.setString(5, x.reason());
          ps.setString(6, now);
        });
    log.info(
        "Seeded {} employees and {} salary history rows in {} ms",
        data.employees().size(),
        data.history().size(),
        (System.nanoTime() - started) / 1_000_000);
    return data.employees().size();
  }
}
