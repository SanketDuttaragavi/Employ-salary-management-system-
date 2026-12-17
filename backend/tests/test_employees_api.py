from tests.conftest import employee_payload


class TestCreate:
    def test_creates_employee_with_generated_code_and_derived_currency(self, client):
        res = client.post("/api/employees", json=employee_payload(country="IN", salary=2_400_000))
        assert res.status_code == 201
        body = res.json()
        assert body["employee_code"] == f"ACME-{body['id']:06d}"
        assert body["currency"] == "INR"
        assert body["salary_usd"] == 28_800

    def test_initial_salary_is_recorded_in_history(self, client, make_employee):
        emp = make_employee(salary=90_000, hire_date="2021-03-01")
        history = client.get(f"/api/employees/{emp['id']}/salary-history").json()
        assert [(h["salary"], h["reason"], h["effective_date"]) for h in history] == [
            (90_000, "Initial salary", "2021-03-01")
        ]

    def test_email_is_normalised_and_must_be_unique(self, client, make_employee):
        make_employee(email="Jane@Acme.test")
        res = client.post("/api/employees", json=employee_payload(email="jane@acme.test"))
        assert res.status_code == 409

    def test_rejects_unknown_country(self, client):
        res = client.post("/api/employees", json=employee_payload(country="XX"))
        assert res.status_code == 422

    def test_rejects_non_positive_salary(self, client):
        assert client.post("/api/employees", json=employee_payload(salary=0)).status_code == 422

    def test_rejects_future_hire_date(self, client):
        res = client.post("/api/employees", json=employee_payload(hire_date="2999-01-01"))
        assert res.status_code == 422

    def test_rejects_blank_name(self, client):
        res = client.post("/api/employees", json=employee_payload(full_name="  "))
        assert res.status_code == 422


class TestReadDelete:
    def test_get_missing_returns_404(self, client):
        assert client.get("/api/employees/999").status_code == 404

    def test_delete_removes_employee_and_history(self, client, make_employee):
        emp = make_employee()
        assert client.delete(f"/api/employees/{emp['id']}").status_code == 204
        assert client.get(f"/api/employees/{emp['id']}").status_code == 404
        assert client.get(f"/api/employees/{emp['id']}/salary-history").status_code == 404


class TestUpdate:
    def test_updates_profile_fields(self, client, make_employee):
        emp = make_employee()
        res = client.patch(f"/api/employees/{emp['id']}", json={"job_title": "Staff Engineer"})
        assert res.status_code == 200
        assert res.json()["job_title"] == "Staff Engineer"

    def test_salary_cannot_be_changed_via_profile_update(self, client, make_employee):
        emp = make_employee()
        res = client.patch(f"/api/employees/{emp['id']}", json={"salary": 1})
        assert res.status_code == 422

    def test_move_within_same_currency_keeps_salary(self, client, make_employee):
        emp = make_employee(country="DE", salary=70_000)
        res = client.patch(f"/api/employees/{emp['id']}", json={"country": "FR"})
        assert res.json()["country"] == "FR"
        assert res.json()["salary"] == 70_000

    def test_move_to_new_currency_requires_new_salary(self, client, make_employee):
        emp = make_employee(country="US")
        res = client.patch(f"/api/employees/{emp['id']}", json={"country": "IN"})
        assert res.status_code == 422
        assert "INR" in res.json()["detail"]

    def test_relocation_records_history(self, client, make_employee):
        emp = make_employee(country="US", salary=100_000)
        res = client.patch(f"/api/employees/{emp['id']}", json={"country": "GB", "salary": 80_000})
        assert res.status_code == 200
        assert (res.json()["currency"], res.json()["salary"]) == ("GBP", 80_000)
        latest = client.get(f"/api/employees/{emp['id']}/salary-history").json()[0]
        assert (latest["salary"], latest["currency"], latest["reason"]) == (
            80_000, "GBP", "Relocation to GB",
        )  # fmt: skip

    def test_email_conflict_on_update(self, client, make_employee):
        make_employee(email="taken@acme.test")
        emp = make_employee()
        res = client.patch(f"/api/employees/{emp['id']}", json={"email": "taken@acme.test"})
        assert res.status_code == 409


class TestSalaryChange:
    def test_change_updates_salary_and_appends_history(self, client, make_employee):
        emp = make_employee(salary=100_000)
        res = client.post(
            f"/api/employees/{emp['id']}/salary",
            json={"salary": 110_000, "reason": "Annual review", "effective_date": "2024-04-01"},
        )
        assert res.status_code == 200
        assert res.json()["salary"] == 110_000
        history = client.get(f"/api/employees/{emp['id']}/salary-history").json()
        assert [h["reason"] for h in history] == ["Annual review", "Initial salary"]

    def test_requires_reason(self, client, make_employee):
        emp = make_employee()
        res = client.post(f"/api/employees/{emp['id']}/salary", json={"salary": 1, "reason": ""})
        assert res.status_code == 422

    def test_rejects_unchanged_salary(self, client, make_employee):
        emp = make_employee(salary=100_000)
        res = client.post(
            f"/api/employees/{emp['id']}/salary", json={"salary": 100_000, "reason": "x"}
        )
        assert res.status_code == 422

    def test_rejects_effective_date_before_hire(self, client, make_employee):
        emp = make_employee(hire_date="2022-01-10")
        res = client.post(
            f"/api/employees/{emp['id']}/salary",
            json={"salary": 120_000, "reason": "x", "effective_date": "2020-01-01"},
        )
        assert res.status_code == 422


class TestList:
    def test_paginates_with_total(self, client, make_employee):
        for _ in range(7):
            make_employee()
        page = client.get("/api/employees", params={"page": 2, "page_size": 3}).json()
        assert page["total"] == 7
        assert len(page["items"]) == 3
        assert page["page"] == 2

    def test_search_matches_name_email_and_code(self, client, make_employee):
        alice = make_employee(full_name="Alice Smith", email="alice@acme.test")
        make_employee(full_name="Bob Jones", email="bob@acme.test")
        for term in ("alice", "ALICE@", alice["employee_code"]):
            items = client.get("/api/employees", params={"search": term}).json()["items"]
            assert [i["id"] for i in items] == [alice["id"]], term

    def test_filters_combine(self, client, make_employee):
        target = make_employee(country="IN", department="Sales", job_title="Account Executive")
        make_employee(country="IN", department="Engineering")
        make_employee(country="US", department="Sales", job_title="Account Executive")
        params = {"country": "in", "department": "Sales", "job_title": "Account Executive"}
        items = client.get("/api/employees", params=params).json()["items"]
        assert [i["id"] for i in items] == [target["id"]]

    def test_sort_by_salary_usd_compares_across_currencies(self, client, make_employee):
        inr = make_employee(country="IN", salary=5_000_000)  # 60k USD
        usd = make_employee(country="US", salary=70_000)
        items = client.get("/api/employees", params={"sort": "salary_usd", "order": "desc"}).json()[
            "items"
        ]
        assert [i["id"] for i in items] == [usd["id"], inr["id"]]

    def test_rejects_unknown_sort_field(self, client):
        assert client.get("/api/employees", params={"sort": "password"}).status_code == 422

    def test_page_size_is_capped(self, client):
        assert client.get("/api/employees", params={"page_size": 10_000}).status_code == 422


def test_meta_lists_countries_and_existing_values(client, make_employee):
    make_employee(department="Finance", job_title="Accountant")
    meta = client.get("/api/meta").json()
    assert {"code": "IN", "name": "India", "currency": "INR", "usd_per_unit": 0.012} in meta[
        "countries"
    ]
    assert meta["departments"] == ["Finance"]
    assert meta["job_titles"] == ["Accountant"]
