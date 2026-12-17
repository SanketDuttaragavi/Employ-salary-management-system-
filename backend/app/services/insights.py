"""Answers to "how does the org pay people?".

Approach: one indexed scan of (group_key, country, salary) and exact statistics in Python
(SQLite has no MEDIAN/PERCENTILE). At 10k employees this is a few milliseconds — see
docs/PERFORMANCE.md for measurements and how this would change at larger scale.

Currency rule: statistics *within one country* are reported in that country's local
currency (the unit HR negotiates in); anything spanning countries is normalised to USD.
"""

from collections import defaultdict
from collections.abc import Iterable

from pydantic import BaseModel
from sqlalchemy import select
from sqlalchemy.orm import InstrumentedAttribute, Session

from app.domain.currency import COUNTRIES, FX_RATES_AS_OF, get_country, to_usd
from app.domain.statistics import Summary, histogram, nice_bucket_size, summarize
from app.models import Employee


class Stats(BaseModel):
    headcount: int
    min: float | None
    max: float | None
    mean: float | None
    median: float | None
    p25: float | None
    p75: float | None

    @classmethod
    def of(cls, s: Summary) -> "Stats":
        return cls(
            headcount=s.count, min=s.min, max=s.max, mean=s.mean,
            median=s.median, p25=s.p25, p75=s.p75,
        )  # fmt: skip


class Overview(BaseModel):
    headcount: int
    countries: int
    departments: int
    job_titles: int
    total_payroll_usd: float
    salary_usd: Stats
    fx_rates_as_of: str


class CountryStats(BaseModel):
    country: str
    country_name: str
    currency: str
    local: Stats
    usd: Stats
    total_payroll_usd: float


class GroupStats(BaseModel):
    key: str
    currency: str
    stats: Stats


class Bucket(BaseModel):
    lower: float
    upper: float
    count: int


class Distribution(BaseModel):
    currency: str
    bucket_size: float
    buckets: list[Bucket]


def _rows(db: Session, key: InstrumentedAttribute | None, country: str | None):
    cols = [Employee.country, Employee.salary] + ([key] if key is not None else [])
    stmt = select(*cols)
    if country:
        stmt = stmt.where(Employee.country == country.upper())
    return db.execute(stmt).all()


def _usd(rows: Iterable) -> list[float]:
    return [to_usd(r.salary, r.country) for r in rows]


def overview(db: Session) -> Overview:
    rows = db.execute(
        select(Employee.country, Employee.salary, Employee.department, Employee.job_title)
    ).all()
    usd = _usd(rows)
    return Overview(
        headcount=len(rows),
        countries=len({r.country for r in rows}),
        departments=len({r.department for r in rows}),
        job_titles=len({r.job_title for r in rows}),
        total_payroll_usd=sum(usd),
        salary_usd=Stats.of(summarize(usd)),
        fx_rates_as_of=FX_RATES_AS_OF,
    )


def by_country(db: Session) -> list[CountryStats]:
    grouped: dict[str, list[int]] = defaultdict(list)
    for r in _rows(db, None, None):
        grouped[r.country].append(r.salary)
    result = []
    for code, salaries in grouped.items():
        c = COUNTRIES[code]
        usd = [s * c.usd_per_unit for s in salaries]
        result.append(
            CountryStats(
                country=code,
                country_name=c.name,
                currency=c.currency,
                local=Stats.of(summarize(salaries)),
                usd=Stats.of(summarize(usd)),
                total_payroll_usd=sum(usd),
            )
        )
    return sorted(result, key=lambda s: s.usd.headcount, reverse=True)


def by_group(db: Session, key: InstrumentedAttribute, country: str | None) -> list[GroupStats]:
    """Stats per value of `key` (job title, department, ...), optionally within a country."""
    rows = _rows(db, key, country)
    currency = get_country(country).currency if country else "USD"
    grouped: dict[str, list[float]] = defaultdict(list)
    for r in rows:
        value = r.salary if country else to_usd(r.salary, r.country)
        grouped[r[2]].append(value)
    result = [
        GroupStats(key=k, currency=currency, stats=Stats.of(summarize(v)))
        for k, v in grouped.items()
    ]
    return sorted(result, key=lambda g: g.stats.median or 0, reverse=True)


def distribution(db: Session, country: str | None, target_buckets: int = 20) -> Distribution:
    rows = _rows(db, None, country)
    values = [float(r.salary) for r in rows] if country else _usd(rows)
    currency = get_country(country).currency if country else "USD"
    if not values:
        return Distribution(currency=currency, bucket_size=0, buckets=[])
    size = nice_bucket_size(min(values), max(values), target_buckets)
    buckets = [Bucket(lower=lo, upper=lo + size, count=n) for lo, n in histogram(values, size)]
    return Distribution(currency=currency, bucket_size=size, buckets=buckets)
