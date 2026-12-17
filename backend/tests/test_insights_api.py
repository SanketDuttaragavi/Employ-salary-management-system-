"""Insight endpoints, checked against small hand-computed datasets."""

import pytest


@pytest.fixture
def org(make_employee):
    # US: 100k, 120k, 200k USD | IN: 2.4M, 3.6M INR (= 28.8k, 43.2k USD)
    make_employee(country="US", salary=100_000, job_title="Engineer", department="Eng")
    make_employee(country="US", salary=120_000, job_title="Engineer", department="Eng")
    make_employee(country="US", salary=200_000, job_title="Manager", department="Sales")
    make_employee(country="IN", salary=2_400_000, job_title="Engineer", department="Eng")
    make_employee(country="IN", salary=3_600_000, job_title="Engineer", department="Eng")


def test_overview(client, org):
    o = client.get("/api/insights/overview").json()
    assert (o["headcount"], o["countries"], o["departments"], o["job_titles"]) == (5, 2, 2, 2)
    assert o["total_payroll_usd"] == pytest.approx(492_000)
    assert o["salary_usd"]["median"] == pytest.approx(100_000)
    assert o["salary_usd"]["mean"] == pytest.approx(98_400)


def test_overview_empty_org(client):
    o = client.get("/api/insights/overview").json()
    assert o["headcount"] == 0
    assert o["salary_usd"]["median"] is None


def test_by_country_reports_local_and_usd(client, org):
    rows = {r["country"]: r for r in client.get("/api/insights/by-country").json()}
    india = rows["IN"]
    assert india["currency"] == "INR"
    assert india["local"]["median"] == 3_000_000
    assert india["usd"]["median"] == pytest.approx(36_000)
    assert rows["US"]["local"]["headcount"] == 3
    # largest headcount first
    assert [r["country"] for r in client.get("/api/insights/by-country").json()] == ["US", "IN"]


def test_by_job_title_within_country_uses_local_currency(client, org):
    rows = client.get("/api/insights/by-job-title", params={"country": "IN"}).json()
    assert rows == [
        {
            "key": "Engineer",
            "currency": "INR",
            "stats": {
                "headcount": 2,
                "min": 2_400_000,
                "max": 3_600_000,
                "mean": 3_000_000,
                "median": 3_000_000,
                "p25": 2_700_000,
                "p75": 3_300_000,
            },  # fmt: skip
        }
    ]


def test_by_job_title_org_wide_is_usd_and_sorted_by_median(client, org):
    rows = client.get("/api/insights/by-job-title").json()
    assert [r["key"] for r in rows] == ["Manager", "Engineer"]
    engineer = rows[1]
    assert engineer["currency"] == "USD"
    assert engineer["stats"]["headcount"] == 4
    assert engineer["stats"]["median"] == pytest.approx((43_200 + 100_000) / 2)


def test_by_department(client, org):
    rows = {r["key"]: r for r in client.get("/api/insights/by-department").json()}
    assert rows["Sales"]["stats"]["headcount"] == 1
    assert rows["Eng"]["stats"]["headcount"] == 4


def test_distribution_buckets_cover_all_employees(client, org):
    d = client.get("/api/insights/distribution").json()
    assert d["currency"] == "USD"
    assert sum(b["count"] for b in d["buckets"]) == 5
    assert all(b["upper"] - b["lower"] == d["bucket_size"] for b in d["buckets"])


def test_distribution_for_country_is_local(client, org):
    d = client.get("/api/insights/distribution", params={"country": "IN"}).json()
    assert d["currency"] == "INR"
    assert sum(b["count"] for b in d["buckets"]) == 2


def test_unknown_country_is_422(client):
    assert client.get("/api/insights/by-job-title", params={"country": "XX"}).status_code == 422
