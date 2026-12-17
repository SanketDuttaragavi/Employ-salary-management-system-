package com.acme.salary.seed;

import com.acme.salary.domain.Country;
import com.acme.salary.domain.Currencies;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Deterministic seed data: a pure function of (count, seed), so demos and tests are reproducible.
 *
 * <p>Salaries are modelled, not uniform noise, so the insights pages show a realistic shape:
 *
 * <pre>current salary (local) = role base USD x country labour cost x lognormal noise / FX rate
 * </pre>
 *
 * Each employee also gets a plausible salary history (initial salary + raises) that ends at the
 * current salary, so the audit-trail feature has data to show.
 */
public final class SeedGenerator {

  /** Fixed "today", so output does not depend on when the seed runs. */
  public static final LocalDate REFERENCE_DATE = LocalDate.of(2026, 12, 1);

  static final LocalDate EARLIEST_HIRE = LocalDate.of(2010, 1, 1);

  record Role(String department, String title, int baseUsd, int weight) {}

  record CountryProfile(String code, double labourCost, int weight) {}

  static final List<Role> ROLES =
      List.of(
          new Role("Engineering", "Software Engineer", 115_000, 30),
          new Role("Engineering", "Senior Software Engineer", 155_000, 18),
          new Role("Engineering", "Staff Engineer", 195_000, 5),
          new Role("Engineering", "Engineering Manager", 185_000, 5),
          new Role("Engineering", "QA Engineer", 85_000, 8),
          new Role("Engineering", "DevOps Engineer", 125_000, 6),
          new Role("Engineering", "Data Scientist", 135_000, 6),
          new Role("Product", "Product Manager", 140_000, 8),
          new Role("Product", "Senior Product Manager", 170_000, 4),
          new Role("Product", "Product Designer", 110_000, 6),
          new Role("Sales", "Sales Development Representative", 60_000, 12),
          new Role("Sales", "Account Executive", 95_000, 14),
          new Role("Sales", "Sales Manager", 145_000, 4),
          new Role("Marketing", "Marketing Specialist", 72_000, 8),
          new Role("Marketing", "Content Writer", 65_000, 4),
          new Role("Marketing", "Marketing Manager", 120_000, 3),
          new Role("Finance", "Accountant", 75_000, 6),
          new Role("Finance", "Financial Analyst", 90_000, 5),
          new Role("Finance", "Finance Manager", 135_000, 2),
          new Role("Human Resources", "HR Generalist", 68_000, 4),
          new Role("Human Resources", "Recruiter", 75_000, 5),
          new Role("Human Resources", "HR Manager", 115_000, 2),
          new Role("Customer Success", "Customer Support Specialist", 50_000, 16),
          new Role("Customer Success", "Customer Success Manager", 85_000, 7),
          new Role("Operations", "Operations Analyst", 70_000, 5),
          new Role("Operations", "Operations Manager", 110_000, 2),
          new Role("Legal", "Legal Counsel", 165_000, 2),
          new Role("Legal", "Paralegal", 68_000, 2));

  static final List<CountryProfile> COUNTRY_PROFILES =
      List.of(
          new CountryProfile("US", 1.00, 30),
          new CountryProfile("IN", 0.28, 20),
          new CountryProfile("GB", 0.75, 10),
          new CountryProfile("DE", 0.78, 8),
          new CountryProfile("CA", 0.78, 6),
          new CountryProfile("FR", 0.68, 5),
          new CountryProfile("NL", 0.74, 4),
          new CountryProfile("AU", 0.76, 4),
          new CountryProfile("SG", 0.72, 4),
          new CountryProfile("JP", 0.62, 3),
          new CountryProfile("BR", 0.32, 3),
          new CountryProfile("MX", 0.30, 3));

  public record SeedEmployee(
      long id,
      String employeeCode,
      String fullName,
      String email,
      String jobTitle,
      String department,
      String country,
      String currency,
      long salary,
      LocalDate hireDate) {}

  public record SeedHistory(
      long employeeId, long salary, String currency, LocalDate effectiveDate, String reason) {}

  public record SeedData(List<SeedEmployee> employees, List<SeedHistory> history) {}

  private SeedGenerator() {}

  public static SeedData generate(int count, long seed) {
    Random rng = new Random(seed);
    List<String> firstNames = load("seed/first_names.txt");
    List<String> lastNames = load("seed/last_names.txt");
    long spanDays = ChronoUnit.DAYS.between(EARLIEST_HIRE, REFERENCE_DATE);

    List<SeedEmployee> employees = new ArrayList<>(count);
    List<SeedHistory> history = new ArrayList<>(count * 3);

    for (long id = 1; id <= count; id++) {
      String first = pick(rng, firstNames);
      String last = pick(rng, lastNames);
      Role role = weighted(rng, ROLES, Role::weight);
      CountryProfile profile = weighted(rng, COUNTRY_PROFILES, CountryProfile::weight);
      Country c = Currencies.get(profile.code());
      // skew towards recent hires (a growing company)
      LocalDate hire = EARLIEST_HIRE.plusDays((long) (spanDays * Math.pow(rng.nextDouble(), 0.6)));

      double noise = Math.exp(rng.nextGaussian() * 0.12); // lognormal, sigma 0.12
      long salary = roundSalary(role.baseUsd() * profile.labourCost() * noise / c.usdPerUnit(), c);

      // Walk backwards from the current salary through yearly raises.
      int tenureYears = (int) (ChronoUnit.DAYS.between(hire, REFERENCE_DATE) / 365);
      int raises = Math.min(tenureYears, rng.nextInt(5));
      List<SeedHistory> events = new ArrayList<>();
      long amount = salary;
      for (int k = 0; k < raises; k++) {
        String reason = raiseReason(rng);
        double pct =
            reason.equals("Promotion")
                ? 0.10 + rng.nextDouble() * 0.10
                : 0.02 + rng.nextDouble() * 0.06;
        LocalDate when = hire.plusDays(365L * (tenureYears - k) - rng.nextInt(61));
        events.add(0, new SeedHistory(id, amount, c.currency(), when, reason));
        amount = roundSalary(amount / (1 + pct), c);
      }
      events.add(0, new SeedHistory(id, amount, c.currency(), hire, "Initial salary"));

      employees.add(
          new SeedEmployee(
              id,
              "ACME-%06d".formatted(id),
              first + " " + last,
              (first + "." + last + "." + id + "@acme.example").toLowerCase(Locale.ROOT),
              role.title(),
              role.department(),
              c.code(),
              c.currency(),
              salary,
              hire));
      history.addAll(events);
    }
    return new SeedData(employees, history);
  }

  /** Round to a "human" granularity: ~1,000 USD-equivalent, as a power of ten locally. */
  static long roundSalary(double amount, Country c) {
    long step = (long) Math.pow(10, Math.max(2, Math.round(Math.log10(1000 / c.usdPerUnit()))));
    return Math.max(step, Math.round(amount / step) * step);
  }

  private static String raiseReason(Random rng) {
    int r = rng.nextInt(9); // weights 6 : 2 : 1
    return r < 6 ? "Annual review" : r < 8 ? "Promotion" : "Market adjustment";
  }

  private static <T> T pick(Random rng, List<T> items) {
    return items.get(rng.nextInt(items.size()));
  }

  private static <T> T weighted(
      Random rng, List<T> items, java.util.function.ToIntFunction<T> weight) {
    int total = items.stream().mapToInt(weight).sum();
    int r = rng.nextInt(total);
    for (T item : items) {
      r -= weight.applyAsInt(item);
      if (r < 0) {
        return item;
      }
    }
    throw new IllegalStateException("unreachable");
  }

  private static List<String> load(String resource) {
    try (InputStream in = SeedGenerator.class.getClassLoader().getResourceAsStream(resource)) {
      if (in == null) {
        throw new IllegalStateException("Missing seed resource " + resource);
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8)
          .lines()
          .map(String::strip)
          .filter(s -> !s.isEmpty())
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
