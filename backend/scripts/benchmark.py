"""Latency benchmark of read endpoints against the seeded DB.

Usage (from backend/, after `python -m app.seed`):  python -W ignore -m scripts.benchmark
"""

import statistics
import time

from fastapi.testclient import TestClient

from app.main import create_app

PATHS = [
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
]
RUNS = 20


def main() -> None:
    app = create_app()
    client = TestClient(app)
    for path in PATHS:
        timings = []
        for _ in range(RUNS):
            started = time.perf_counter()
            res = client.get(path)
            timings.append((time.perf_counter() - started) * 1000)
            assert res.status_code == 200, res.text
        p50, worst = statistics.median(timings), max(timings)
        print(f"{path:66s} p50={p50:6.1f}ms  max={worst:6.1f}ms")
    app.state.engine.dispose()


if __name__ == "__main__":
    main()
