package com.acme.salary.domain;

import static com.acme.salary.domain.Statistics.histogram;
import static com.acme.salary.domain.Statistics.median;
import static com.acme.salary.domain.Statistics.niceBucketSize;
import static com.acme.salary.domain.Statistics.percentile;
import static com.acme.salary.domain.Statistics.summarize;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.acme.salary.domain.Statistics.Bucket;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class StatisticsTest {

  @Nested
  class Median {
    @Test
    void emptyIsNull() {
      assertThat(median(new double[] {})).isNull();
    }

    @Test
    void oddLength() {
      assertThat(median(new double[] {1, 3, 9})).isEqualTo(3);
    }

    @Test
    void evenLengthAveragesMiddlePair() {
      assertThat(median(new double[] {1, 2, 4, 10})).isEqualTo(3);
    }
  }

  @Nested
  class Percentile {
    @Test
    void bounds() {
      assertThat(percentile(new double[] {10, 20, 30}, 0)).isEqualTo(10);
      assertThat(percentile(new double[] {10, 20, 30}, 100)).isEqualTo(30);
    }

    @Test
    void interpolates() {
      assertThat(percentile(new double[] {10, 20, 30, 40}, 25)).isCloseTo(17.5, within(1e-9));
    }

    @Test
    void singleValue() {
      assertThat(percentile(new double[] {5}, 75)).isEqualTo(5);
    }

    @Test
    void rejectsOutOfRange() {
      assertThatThrownBy(() -> percentile(new double[] {1}, 101))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void summarizeUnsortedInputWithoutMutatingIt() {
    double[] input = {50, 10, 30, 20, 40};
    Summary s = summarize(input);
    assertThat(s).isEqualTo(new Summary(5, 10.0, 50.0, 30.0, 30.0, 20.0, 40.0));
    assertThat(input).containsExactly(50, 10, 30, 20, 40);
  }

  @Test
  void summarizeEmpty() {
    assertThat(summarize(new double[] {})).isEqualTo(Summary.EMPTY);
  }

  @Nested
  class Histogram {
    @Test
    void bucketsAreContiguousIncludingEmptyOnes() {
      assertThat(histogram(new double[] {5, 12, 35}, 10))
          .containsExactly(
              new Bucket(0, 1), new Bucket(10, 1), new Bucket(20, 0), new Bucket(30, 1));
    }

    @Test
    void boundaryValueGoesToUpperBucket() {
      assertThat(histogram(new double[] {10}, 10)).containsExactly(new Bucket(10, 1));
    }

    @Test
    void empty() {
      assertThat(histogram(new double[] {}, 10)).isEmpty();
    }

    @Test
    void invalidBucketSize() {
      assertThatThrownBy(() -> histogram(new double[] {1}, 0))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void niceBucketSizeRoundsUpToNiceStep() {
    assertThat(niceBucketSize(0, 190_000, 20)).isEqualTo(10_000);
    assertThat(niceBucketSize(0, 300_000, 20)).isEqualTo(20_000);
    assertThat(niceBucketSize(0, 450_000, 20)).isEqualTo(25_000);
    assertThat(niceBucketSize(5, 5, 20)).isEqualTo(1.0);
  }
}
