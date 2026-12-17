"""App wiring: health check and serving the built single-page app."""

import pytest
from fastapi.testclient import TestClient

from app.main import create_app


def test_health():
    with TestClient(create_app("sqlite://")) as c:
        assert c.get("/api/health").json() == {"status": "ok"}


@pytest.fixture
def spa_client(tmp_path):
    (tmp_path / "assets").mkdir()
    (tmp_path / "assets" / "app.js").write_text("console.log('hi')")
    (tmp_path / "index.html").write_text("<html>spa</html>")
    (tmp_path.parent / "secret.txt").write_text("nope")
    with TestClient(create_app("sqlite://", static_dir=tmp_path)) as c:
        yield c


def test_serves_index_for_client_side_routes(spa_client):
    for path in ("/", "/employees", "/insights?country=IN"):
        res = spa_client.get(path)
        assert res.status_code == 200 and "spa" in res.text, path


def test_serves_static_assets(spa_client):
    assert "hi" in spa_client.get("/assets/app.js").text


def test_unknown_api_route_is_404_not_index(spa_client):
    assert spa_client.get("/api/nope").status_code == 404


def test_api_still_works_with_spa_mounted(spa_client):
    assert spa_client.get("/api/employees").status_code == 200


def test_no_path_traversal(spa_client):
    res = spa_client.get("/..%2Fsecret.txt")
    assert "nope" not in res.text
