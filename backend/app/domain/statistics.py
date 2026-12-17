"""Pure statistics helpers. No I/O, so they are cheap to test exhaustively."""

import math
from collections.abc import Sequence
from dataclasses import dataclass


def median(values: Sequence[float]) -> float | None:
    """Exact median of an already *sorted* sequence; None when empty."""
    n = len(values)
    if n == 0:
        return None
    mid = n // 2
    if n % 2:
        return float(values[mid])
    return (values[mid - 1] + values[mid]) / 2


def percentile(sorted_values: Sequence[float], p: float) -> float | None:
    """Linear-interpolated percentile (same as numpy's default) of sorted data."""
    if not 0 <= p <= 100:
        raise ValueError("p must be between 0 and 100")
    n = len(sorted_values)
    if n == 0:
        return None
    rank = (p / 100) * (n - 1)
    lo = int(rank)
    hi = min(lo + 1, n - 1)
    frac = rank - lo
    return sorted_values[lo] + (sorted_values[hi] - sorted_values[lo]) * frac


@dataclass(frozen=True)
class Summary:
    count: int
    min: float | None
    max: float | None
    mean: float | None
    median: float | None
    p25: float | None
    p75: float | None


def summarize(values: Sequence[float]) -> Summary:
    """Summary statistics for an unsorted collection of numbers."""
    data = sorted(values)
    if not data:
        return Summary(0, None, None, None, None, None, None)
    return Summary(
        count=len(data),
        min=float(data[0]),
        max=float(data[-1]),
        mean=sum(data) / len(data),
        median=median(data),
        p25=percentile(data, 25),
        p75=percentile(data, 75),
    )


def histogram(values: Sequence[float], bucket_size: float) -> list[tuple[float, int]]:
    """Fixed-width buckets as (lower_bound, count), contiguous from the lowest bucket
    to the highest so the UI can render empty buckets as gaps."""
    if bucket_size <= 0:
        raise ValueError("bucket_size must be positive")
    if not values:
        return []
    counts: dict[int, int] = {}
    for v in values:
        idx = int(v // bucket_size)
        counts[idx] = counts.get(idx, 0) + 1
    lo, hi = min(counts), max(counts)
    return [(i * bucket_size, counts.get(i, 0)) for i in range(lo, hi + 1)]


def nice_bucket_size(lo: float, hi: float, target_buckets: int = 20) -> float:
    """A human-friendly bucket width (1, 2, 2.5 or 5 x 10^k) giving ~target_buckets."""
    span = hi - lo
    if span <= 0:
        return 1.0
    raw = span / target_buckets
    magnitude = 10 ** math.floor(math.log10(raw))
    for step in (1, 2, 2.5, 5, 10):
        if raw <= step * magnitude:
            return step * magnitude
    return 10 * magnitude  # pragma: no cover - loop always returns
