package com.acme.salary.insights;

import com.acme.salary.domain.Summary;
import java.util.List;

/** Response records for the insights API. */
public final class InsightDtos {

  private InsightDtos() {}

  public record Stats(
      int headcount, Double min, Double max, Double mean, Double median, Double p25, Double p75) {

    static Stats of(Summary s) {
      return new Stats(s.count(), s.min(), s.max(), s.mean(), s.median(), s.p25(), s.p75());
    }
  }

  public record Overview(
      int headcount,
      int countries,
      int departments,
      int jobTitles,
      double totalPayrollUsd,
      Stats salaryUsd,
      String fxRatesAsOf) {}

  public record CountryStats(
      String country,
      String countryName,
      String currency,
      Stats local,
      Stats usd,
      double totalPayrollUsd) {}

  public record GroupStats(String key, String currency, Stats stats) {}

  public record Bucket(double lower, double upper, int count) {}

  public record Distribution(String currency, double bucketSize, List<Bucket> buckets) {}
}
