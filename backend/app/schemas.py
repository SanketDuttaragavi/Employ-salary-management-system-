"""Pydantic request/response models: the API contract."""

from datetime import date
from typing import Annotated, Literal

from pydantic import BaseModel, ConfigDict, Field, StringConstraints, field_validator

from app.domain.currency import COUNTRIES

NonEmpty = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=200)]
Email = Annotated[
    str,
    StringConstraints(
        strip_whitespace=True, to_lower=True, max_length=254, pattern=r"^[^@\s]+@[^@\s]+\.[^@\s]+$"
    ),
]
Salary = Annotated[int, Field(gt=0, le=1_000_000_000)]

SortField = Literal[
    "full_name", "employee_code", "job_title", "department", "country", "hire_date",
    "salary", "salary_usd",
]  # fmt: skip


def _validate_country(v: str | None) -> str | None:
    if v is None:
        return v
    code = v.strip().upper()
    if code not in COUNTRIES:
        raise ValueError(f"Unsupported country code: {v!r}")
    return code


def _validate_hire_date(v: date | None) -> date | None:
    if v is not None and v > date.today():
        raise ValueError("hire_date cannot be in the future")
    return v


class EmployeeCreate(BaseModel):
    full_name: NonEmpty
    email: Email
    job_title: NonEmpty
    department: NonEmpty
    country: str
    salary: Salary
    hire_date: date

    _country = field_validator("country")(_validate_country)
    _hire = field_validator("hire_date")(_validate_hire_date)


class EmployeeUpdate(BaseModel):
    """Partial update of profile fields.

    Salary is normally changed through the dedicated salary endpoint (so a reason is
    recorded). The one exception is a move to a country with a different currency: the
    old amount is meaningless in the new currency, so the caller must send the new salary
    in the same request and the change is recorded in history as a relocation.
    """

    full_name: NonEmpty | None = None
    email: Email | None = None
    job_title: NonEmpty | None = None
    department: NonEmpty | None = None
    country: str | None = None
    hire_date: date | None = None
    salary: Salary | None = None

    _country = field_validator("country")(_validate_country)
    _hire = field_validator("hire_date")(_validate_hire_date)


class SalaryChange(BaseModel):
    salary: Salary
    reason: NonEmpty
    effective_date: date | None = None  # defaults to today


class EmployeeOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    employee_code: str
    full_name: str
    email: str
    job_title: str
    department: str
    country: str
    currency: str
    salary: int
    salary_usd: int
    hire_date: date


class EmployeePage(BaseModel):
    items: list[EmployeeOut]
    total: int
    page: int
    page_size: int


class SalaryHistoryOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    salary: int
    currency: str
    effective_date: date
    reason: str


class CountryOut(BaseModel):
    code: str
    name: str
    currency: str
    usd_per_unit: float


class MetaOut(BaseModel):
    countries: list[CountryOut]
    departments: list[str]
    job_titles: list[str]
    fx_rates_as_of: str
