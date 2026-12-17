package com.acme.salary.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;

/** Pure statistics helpers. No I/O, so they are cheap to test exhaustively. */
public final class Statistics {

  private Statistics() {}

  /** Exact median of already sorted values; null when empty. */
  public static Double median(double[] sorted) {
    int n = sorted.length;
    if (n == 0) {
      return null;
    }
    int mid = n / 2;
    return n % 2 == 1 ? sorted[mid] : (sorted[mid - 1] + sorted[mid]) / 2;
  }

  /** Linear-interpolated percentile (numpy's default) of sorted values; null when empty. */
  public static Double percentile(double[] sorted, double p) {
    if (p < 0 || p > 100) {
      throw new IllegalArgumentException("p must be between 0 and 100");
    }
    int n = sorted.length;
    if (n == 0) {
      return null;
    }
    double rank = (p / 100) * (n - 1);
    int lo = (int) rank;
    int hi = Math.min(lo + 1, n - 1);
    return sorted[lo] + (sorted[hi] - sorted[lo]) * (rank - lo);
  }

  /** Summary statistics of unsorted values (the input is not modified). */
  public static Summary summarize(double[] values) {
    if (values.length == 0) {
      return Summary.EMPTY;
    }
    double[] data = values.clone();
    Arrays.sort(data);
    double sum = 0;
    for (double v : data) {
      sum += v;
    }
    return new Summary(
        data.length,
        data[0],
        data[data.length - 1],
        sum / data.length,
        median(data),
        percentile(data, 25),
        percentile(data, 75));
  }

  public record Bucket(double lower, int count) {}

  /**
   * Fixed-width buckets, contiguous from the lowest to the highest non-empty bucket so the UI can
   * render empty buckets as gaps. A value on a boundary goes to the upper bucket.
   */
  public static List<Bucket> histogram(double[] values, double bucketSize) {
    if (bucketSize <= 0) {
      throw new IllegalArgumentException("bucketSize must be positive");
    }
    if (values.length == 0) {
      return List.of();
    }
    TreeMap<Long, Integer> counts = new TreeMap<>();
    for (double v : values) {
      counts.merge((long) Math.floor(v / bucketSize), 1, Integer::sum);
    }
    List<Bucket> buckets = new ArrayList<>();
    for (long i = counts.firstKey(); i <= counts.lastKey(); i++) {
      buckets.add(new Bucket(i * bucketSize, counts.getOrDefault(i, 0)));
    }
    return buckets;
  }

  /** A human-friendly bucket width (1, 2, 2.5 or 5 x 10^k) giving about targetBuckets buckets. */
  public static double niceBucketSize(double lo, double hi, int targetBuckets) {
    double span = hi - lo;
    if (span <= 0) {
      return 1.0;
    }
    double raw = span / targetBuckets;
    double magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
    for (double step : new double[] {1, 2, 2.5, 5}) {
      if (raw <= step * magnitude) {
        return step * magnitude;
      }
    }
    return 10 * magnitude;
  }
}
