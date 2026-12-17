"""Deterministic seed data: `python -m app.seed --count 10000 --reset`.

Generation is a pure function of (count, seed) so tests and demos are reproducible.
Salaries are modelled, not uniform noise, so the insights pages show realistic shape:

    current_salary_local = role_base_usd x country_labour_cost x lognormal_noise / fx_rate

Each employee also gets a plausible salary history (initial salary + raises) ending at the
current salary, so the audit-trail feature has data to show.
"""

import argparse
import math
import random
import time
from dataclasses import dataclass
from datetime import date, timedelta
from pathlib import Path

from sqlalchemy import Engine, delete, func, insert, select

from app.db import init_db, make_engine
from app.domain.currency import COUNTRIES
from app.models import Employee, SalaryHistory

DATA_DIR = Path(__file__).parent / "seed_data"
REFERENCE_DATE = date(2026, 12, 1)  # fixed "today" => deterministic output
EARLIEST_HIRE = date(2010, 1, 1)

# department -> [(job title, base annual salary in USD for a US employee, relative frequency)]
ROLES: dict[str, list[tuple[str, int, int]]] = {
    "Engineering": [
        ("Software Engineer", 115_000, 30), ("Senior Software Engineer", 155_000, 18),
        ("Staff Engineer", 195_000, 5), ("Engineering Manager", 185_000, 5),
        ("QA Engineer", 85_000, 8), ("DevOps Engineer", 125_000, 6), ("Data Scientist", 135_000, 6),
    ],
    "Product": [
        ("Product Manager", 140_000, 8), ("Senior Product Manager", 170_000, 4),
        ("Product Designer", 110_000, 6),
    ],
    "Sales": [
        ("Sales Development Representative", 60_000, 12), ("Account Executive", 95_000, 14),
        ("Sales Manager", 145_000, 4),
    ],
    "Marketing": [
        ("Marketing Specialist", 72_000, 8), ("Content Writer", 65_000, 4),
        ("Marketing Manager", 120_000, 3),
    ],
    "Finance": [
        ("Accountant", 75_000, 6), ("Financial Analyst", 90_000, 5),
        ("Finance Manager", 135_000, 2),
    ],
    "Human Resources": [
        ("HR Generalist", 68_000, 4), ("Recruiter", 75_000, 5), ("HR Manager", 115_000, 2),
    ],
    "Customer Success": [
        ("Customer Support Specialist", 50_000, 16), ("Customer Success Manager", 85_000, 7),
    ],
    "Operations": [("Operations Analyst", 70_000, 5), ("Operations Manager", 110_000, 2)],
    "Legal": [("Legal Counsel", 165_000, 2), ("Paralegal", 68_000, 2)],
}  # fmt: skip

# country -> (labour-cost multiplier vs US, share of headcount)
COUNTRY_PROFILE: dict[str, tuple[float, int]] = {
    "US": (1.00, 30), "IN": (0.28, 20), "GB": (0.75, 10), "DE": (0.78, 8), "CA": (0.78, 6),
    "FR": (0.68, 5), "NL": (0.74, 4), "AU": (0.76, 4), "SG": (0.72, 4), "JP": (0.62, 3),
    "BR": (0.32, 3), "MX": (0.30, 3),
}  # fmt: skip

RAISE_REASONS = (("Annual review", 6), ("Promotion", 2), ("Market adjustment", 1))


@dataclass(frozen=True)
class SeedData:
    employees: list[dict]
    history: list[dict]


def _load(name: str) -> list[str]:
    return [line.strip() for line in (DATA_DIR / name).read_text().splitlines() if line.strip()]


def _round_salary(amount: float, usd_per_unit: float) -> int:
    """Round to a 'human' granularity: ~1,000 USD-equivalent, as a power of ten locally."""
    step = 10 ** max(2, round(math.log10(1000 / usd_per_unit)))
    return max(step, int(round(amount / step) * step))


def generate(count: int, seed: int = 42) -> SeedData:
    rng = random.Random(seed)
    first_names, last_names = _load("first_names.txt"), _load("last_names.txt")
    roles = [(dept, title, base, w) for dept, rs in ROLES.items() for title, base, w in rs]
    countries = list(COUNTRY_PROFILE)
    country_weights = [COUNTRY_PROFILE[c][1] for c in countries]
    reasons, reason_weights = zip(*RAISE_REASONS, strict=True)
    span_days = (REFERENCE_DATE - EARLIEST_HIRE).days

    employees: list[dict] = []
    history: list[dict] = []
    for emp_id in range(1, count + 1):
        first, last = rng.choice(first_names), rng.choice(last_names)
        dept, title, base_usd, _ = rng.choices(roles, weights=[r[3] for r in roles])[0]
        country = rng.choices(countries, weights=country_weights)[0]
        c = COUNTRIES[country]
        # skew towards recent hires (growing company)
        hire = EARLIEST_HIRE + timedelta(days=int(span_days * rng.random() ** 0.6))

        noise = rng.lognormvariate(0, 0.12)
        salary = _round_salary(
            base_usd * COUNTRY_PROFILE[country][0] * noise / c.usd_per_unit, c.usd_per_unit
        )

        # history: walk backwards from the current salary through yearly raises
        tenure_years = (REFERENCE_DATE - hire).days // 365
        n_raises = min(tenure_years, rng.randint(0, 4))
        events = []
        amount = salary
        for k in range(n_raises):
            reason = rng.choices(reasons, weights=reason_weights)[0]
            pct = rng.uniform(0.10, 0.20) if reason == "Promotion" else rng.uniform(0.02, 0.08)
            when = hire + timedelta(days=365 * (tenure_years - k) - rng.randint(0, 60))
            events.append((when, amount, reason))
            amount = _round_salary(amount / (1 + pct), c.usd_per_unit)
        events.append((hire, amount, "Initial salary"))

        employees.append(
            {
                "id": emp_id,
                "employee_code": f"ACME-{emp_id:06d}",
                "full_name": f"{first} {last}",
                "email": f"{first}.{last}.{emp_id}@acme.example".lower(),
                "job_title": title,
                "department": dept,
                "country": country,
                "currency": c.currency,
                "salary": salary,
                "hire_date": hire,
            }
        )
        history.extend(
            {
                "employee_id": emp_id,
                "salary": amt,
                "currency": c.currency,
                "effective_date": when,
                "reason": reason,
            }
            for when, amt, reason in reversed(events)
        )
    return SeedData(employees, history)


def seed_database(engine: Engine, count: int = 10_000, seed: int = 42, reset: bool = True) -> int:
    init_db(engine)
    data = generate(count, seed)
    with engine.begin() as conn:  # one transaction => all-or-nothing, and fast in SQLite
        if reset:
            conn.execute(delete(SalaryHistory))
            conn.execute(delete(Employee))
        conn.execute(insert(Employee), data.employees)
        conn.execute(insert(SalaryHistory), data.history)
    return len(data.employees)


def is_empty(engine: Engine) -> bool:
    init_db(engine)
    with engine.connect() as conn:
        return not conn.scalar(select(func.count(Employee.id)))


def main() -> None:  # pragma: no cover - CLI wrapper
    from app.config import get_settings

    parser = argparse.ArgumentParser(description="Seed the salary database")
    parser.add_argument("--count", type=int, default=10_000)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--database-url", default=get_settings().database_url)
    parser.add_argument("--no-reset", action="store_true", help="append instead of replacing")
    parser.add_argument(
        "--if-empty", action="store_true", help="only seed when there are no employees (deploys)"
    )
    args = parser.parse_args()

    engine = make_engine(args.database_url)
    if args.if_empty and not is_empty(engine):
        print("Database already has employees; skipping seed")
        return

    started = time.perf_counter()
    n = seed_database(engine, args.count, args.seed, not args.no_reset)
    print(f"Seeded {n} employees in {time.perf_counter() - started:.2f}s -> {args.database_url}")


if __name__ == "__main__":  # pragma: no cover
    main()
