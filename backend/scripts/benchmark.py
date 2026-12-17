"""Latency benchmark of read endpoints against the seeded DB: `python -m scripts.benchmark`."""

import statistics
import time

from fastapi.testclient import TestClient

from app.main import create_app

c = TestClient(create_app())
for path in [
    "/api/insights/overview",
    "/api/insights/by-country",
    "/api/insights/by-job-title?country=IN",
    "/api/insights/by-job-title",
    "/api/insights/by-department",
    "/api/insights/distribution",
    "/api/employees?page=1",
    "/api/employees?search=sharma&sort=salary_usd&order=desc",
    "/api/employees?country=US&job_title=Software%20Engineer&page=5",
    "/api/meta",
]:
    ts = []
    for _ in range(20):
        t = time.perf_counter()
        r = c.get(path)
        ts.append((time.perf_counter() - t) * 1000)
        assert r.status_code == 200
    print(f"{path:75s} p50={statistics.median(ts):6.1f}ms max={max(ts):6.1f}ms")
o = c.get("/api/insights/overview").json()
print(o)
for r in c.get("/api/insights/by-country").json()[:4]:
    print(
        r["country"],
        r["local"]["headcount"],
        r["currency"],
        r["local"]["median"],
        round(r["usd"]["median"]),
    )
for r in c.get("/api/insights/by-job-title?country=IN").json()[:4]:
    print(r["key"], r["stats"]["headcount"], r["stats"]["median"])
