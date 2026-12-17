import pytest

from app.domain.statistics import histogram, median, nice_bucket_size, percentile, summarize


class TestMedian:
    def test_empty(self):
        assert median([]) is None

    def test_odd_length(self):
        assert median([1, 3, 9]) == 3

    def test_even_length_averages_middle_pair(self):
        assert median([1, 2, 4, 10]) == 3


class TestPercentile:
    def test_bounds(self):
        assert percentile([10, 20, 30], 0) == 10
        assert percentile([10, 20, 30], 100) == 30

    def test_interpolates(self):
        assert percentile([10, 20, 30, 40], 25) == pytest.approx(17.5)

    def test_single_value(self):
        assert percentile([5], 75) == 5

    def test_rejects_out_of_range(self):
        with pytest.raises(ValueError):
            percentile([1], 101)


def test_summarize_unsorted_input():
    s = summarize([50, 10, 30, 20, 40])
    assert (s.count, s.min, s.max, s.mean, s.median) == (5, 10, 50, 30, 30)
    assert (s.p25, s.p75) == (20, 40)


def test_summarize_empty():
    s = summarize([])
    assert s.count == 0 and s.median is None and s.mean is None


class TestHistogram:
    def test_buckets_are_contiguous_including_empty_ones(self):
        assert histogram([5, 12, 35], 10) == [(0, 1), (10, 1), (20, 0), (30, 1)]

    def test_boundary_value_goes_to_upper_bucket(self):
        assert histogram([10], 10) == [(10, 1)]

    def test_empty(self):
        assert histogram([], 10) == []

    def test_invalid_bucket_size(self):
        with pytest.raises(ValueError):
            histogram([1], 0)


class TestNiceBucketSize:
    def test_rounds_up_to_nice_step(self):
        assert nice_bucket_size(0, 190_000, 20) == 10_000
        assert nice_bucket_size(0, 300_000, 20) == 20_000
        assert nice_bucket_size(0, 450_000, 20) == 25_000

    def test_degenerate_range(self):
        assert nice_bucket_size(5, 5) == 1.0
