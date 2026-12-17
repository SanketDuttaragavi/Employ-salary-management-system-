from collections import Counter

import pytest
from sqlalchemy import func, select

from app.db import make_engine, make_session_factory
from app.domain.currency import COUNTRIES
from app.models import Employee, SalaryHistory
from app.seed import REFERENCE_DATE, _round_salary, generate, seed_database


@pytest.fixture
def engine():
    e = make_engine("sqlite://")
    yield e
    e.dispose()


@pytest.fixture(scope="module")
def data():
    return generate(2_000, seed=7)


def test_is_deterministic():
    assert generate(50, seed=1) == generate(50, seed=1)
    assert generate(50, seed=1) != generate(50, seed=2)


def test_generates_requested_count_with_unique_identifiers(data):
    assert len(data.employees) == 2_000
    assert len({e["email"] for e in data.employees}) == 2_000
    assert len({e["employee_code"] for e in data.employees}) == 2_000


def test_currency_matches_country_and_values_are_sane(data):
    for e in data.employees:
        assert e["currency"] == COUNTRIES[e["country"]].currency
        assert e["salary"] > 0
        assert e["hire_date"] <= REFERENCE_DATE


def test_covers_every_country(data):
    assert set(Counter(e["country"] for e in data.employees)) == set(COUNTRIES)


def test_history_is_chronological_and_ends_at_current_salary(data):
    by_emp: dict[int, list[dict]] = {}
    for h in data.history:
        by_emp.setdefault(h["employee_id"], []).append(h)
    for e in data.employees:
        events = by_emp[e["id"]]
        assert events[0]["reason"] == "Initial salary"
        assert events[0]["effective_date"] == e["hire_date"]
        assert events[-1]["salary"] == e["salary"]
        dates = [h["effective_date"] for h in events]
        assert dates == sorted(dates)


def test_salaries_are_rounded_to_human_granularity():
    assert _round_salary(123_456, 1.0) == 123_000  # USD -> thousands
    assert _round_salary(2_345_678, 0.012) == 2_300_000  # INR -> lakhs


def test_seed_database_inserts_and_resets(engine):
    seed_database(engine, count=300, seed=3)
    seed_database(engine, count=200, seed=3)  # reset => replaces, not appends
    with make_session_factory(engine)() as db:
        assert db.scalar(select(func.count(Employee.id))) == 200
        assert db.scalar(select(func.count(func.distinct(SalaryHistory.employee_id)))) == 200


def test_is_empty(engine):
    from app.seed import is_empty

    assert is_empty(engine)
    seed_database(engine, count=5)
    assert not is_empty(engine)
