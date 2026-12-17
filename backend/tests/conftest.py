import itertools

import pytest
from fastapi.testclient import TestClient

from app.main import create_app

_seq = itertools.count(1)


@pytest.fixture
def app():
    application = create_app("sqlite://")  # fresh in-memory DB per test => isolated & fast
    yield application
    application.state.engine.dispose()


@pytest.fixture
def client(app):
    with TestClient(app) as c:
        yield c


@pytest.fixture
def db(app):
    with app.state.session_factory() as session:
        yield session


def employee_payload(**overrides):
    n = next(_seq)
    data = {
        "full_name": f"Test Person {n}",
        "email": f"person{n}@acme.test",
        "job_title": "Software Engineer",
        "department": "Engineering",
        "country": "US",
        "salary": 100_000,
        "hire_date": "2022-01-10",
    }
    data.update(overrides)
    return data


@pytest.fixture
def make_employee(client):
    def _make(**overrides):
        res = client.post("/api/employees", json=employee_payload(**overrides))
        assert res.status_code == 201, res.text
        return res.json()

    return _make
