package com.acme.salary.insights;

import static com.acme.salary.domain.Statistics.summarize;

import com.acme.salary.domain.Country;
import com.acme.salary.domain.Currencies;
import com.acme.salary.domain.Statistics;
import com.acme.salary.insights.InsightDtos.Bucket;
import com.acme.salary.insights.InsightDtos.CountryStats;
import com.acme.salary.insights.InsightDtos.Distribution;
import com.acme.salary.insights.InsightDtos.GroupStats;
import com.acme.salary.insights.InsightDtos.Overview;
import com.acme.salary.insights.InsightDtos.Stats;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Answers to "how does the org pay people?".
 *
 * <p>Approach: one narrow scan of (country, salary, group key) and exact statistics in Java (SQLite
 * has no MEDIAN/PERCENTILE). At 10k employees this takes a few milliseconds; see
 * docs/PERFORMANCE.md.
 *
 * <p>Currency rule: statistics <em>within one country</em> are in that country's local currency
 * (the unit HR negotiates in); anything spanning countries is normalised to USD.
 */
@Service
@Transactional(readOnly = true)
public class InsightsService {

  /** What to group by. Attribute names are fixed here, never taken from user input. */
  public enum Dimension {
    JOB_TITLE("jobTitle"),
    DEPARTMENT("department");

    private final String attribute;

    Dimension(String attribute) {
      this.attribute = attribute;
    }
  }

  private static final int TARGET_BUCKETS = 20;

  private final EntityManager em;

  InsightsService(EntityManager em) {
    this.em = em;
  }

  /** A projected row: no entity objects are loaded for insights. */
  public record Row(String country, long salary, String key) {
    double usd() {
      return Currencies.toUsd(salary, country);
    }
  }

  public Overview overview() {
    List<Row> rows = rows("jobTitle", null);
    Set<String> departments =
        new HashSet<>(
            em.createQuery("select distinct e.department from Employee e", String.class)
                .getResultList());
    double[] usd = rows.stream().mapToDouble(Row::usd).toArray();
    return new Overview(
        rows.size(),
        (int) rows.stream().map(Row::country).distinct().count(),
        departments.size(),
        (int) rows.stream().map(Row::key).distinct().count(),
        sum(usd),
        Stats.of(summarize(usd)),
        Currencies.FX_RATES_AS_OF);
  }

  public List<CountryStats> byCountry() {
    Map<String, List<Row>> grouped = group(rows("country", null), Row::country);
    return grouped.entrySet().stream()
        .map(
            entry -> {
              Country c = Currencies.get(entry.getKey());
              double[] local = entry.getValue().stream().mapToDouble(Row::salary).toArray();
              double[] usd = entry.getValue().stream().mapToDouble(Row::usd).toArray();
              return new CountryStats(
                  c.code(),
                  c.name(),
                  c.currency(),
                  Stats.of(summarize(local)),
                  Stats.of(summarize(usd)),
                  sum(usd));
            })
        .sorted(
            Comparator.comparingInt((CountryStats s) -> s.local().headcount())
                .reversed()
                .thenComparing(CountryStats::country))
        .toList();
  }

  /** Stats per job title / department; within a country in local currency, else in USD. */
  public List<GroupStats> byGroup(Dimension dimension, String country) {
    String code = country == null ? null : Currencies.get(country).code();
    String currency = code == null ? "USD" : Currencies.get(code).currency();
    Map<String, List<Row>> grouped = group(rows(dimension.attribute, code), Row::key);
    return grouped.entrySet().stream()
        .map(
            entry -> {
              double[] values =
                  entry.getValue().stream()
                      .mapToDouble(r -> code == null ? r.usd() : r.salary())
                      .toArray();
              return new GroupStats(entry.getKey(), currency, Stats.of(summarize(values)));
            })
        .sorted(
            Comparator.comparing(
                    (GroupStats g) -> g.stats().median(),
                    Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(GroupStats::key))
        .toList();
  }

  public Distribution distribution(String country) {
    String code = country == null ? null : Currencies.get(country).code();
    String currency = code == null ? "USD" : Currencies.get(code).currency();
    double[] values =
        rows("country", code).stream()
            .mapToDouble(r -> code == null ? r.usd() : r.salary())
            .toArray();
    if (values.length == 0) {
      return new Distribution(currency, 0, List.of());
    }
    double min = Arrays.stream(values).min().orElseThrow();
    double max = Arrays.stream(values).max().orElseThrow();
    double size = Statistics.niceBucketSize(min, max, TARGET_BUCKETS);
    List<Bucket> buckets =
        Statistics.histogram(values, size).stream()
            .map(b -> new Bucket(b.lower(), b.lower() + size, b.count()))
            .toList();
    return new Distribution(currency, size, buckets);
  }

  private List<Row> rows(String keyAttribute, String countryCode) {
    // keyAttribute is one of a fixed set of entity attributes (see Dimension), never user input.
    String jpql =
        "select new com.acme.salary.insights.InsightsService$Row(e.country, e.salary, e."
            + keyAttribute
            + ") from Employee e"
            + (countryCode == null ? "" : " where e.country = :country");
    TypedQuery<Row> query = em.createQuery(jpql, Row.class);
    if (countryCode != null) {
      query.setParameter("country", countryCode);
    }
    return query.getResultList();
  }

  private static Map<String, List<Row>> group(List<Row> rows, Function<Row, String> key) {
    Map<String, List<Row>> grouped = new TreeMap<>();
    for (Row r : rows) {
      grouped.computeIfAbsent(key.apply(r), k -> new ArrayList<>()).add(r);
    }
    return grouped;
  }

  private static double sum(double[] values) {
    double total = 0;
    for (double v : values) {
      total += v;
    }
    return total;
  }
}
