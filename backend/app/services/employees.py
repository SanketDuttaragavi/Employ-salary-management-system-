"""Employee use-cases: directory queries, CRUD and salary changes (with history)."""

from dataclasses import dataclass
from datetime import date

from sqlalchemy import ColumnElement, case, func, or_, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.domain.currency import COUNTRIES, currency_for
from app.models import Employee, SalaryHistory
from app.schemas import EmployeeCreate, EmployeeUpdate, SalaryChange
from app.services.errors import BusinessRuleError, ConflictError, NotFoundError

MAX_PAGE_SIZE = 100


def salary_usd_expr() -> ColumnElement[float]:
    """SQL expression converting the local salary to USD, so the DB can sort by it."""
    return case(
        {code: Employee.salary * c.usd_per_unit for code, c in COUNTRIES.items()},
        value=Employee.country,
        else_=None,
    )


@dataclass(frozen=True)
class EmployeeQuery:
    search: str | None = None
    country: str | None = None
    department: str | None = None
    job_title: str | None = None
    sort: str = "full_name"
    order: str = "asc"
    page: int = 1
    page_size: int = 25


def list_employees(db: Session, q: EmployeeQuery) -> tuple[list[Employee], int]:
    filters = []
    if q.search:
        term = f"%{q.search.strip()}%"
        filters.append(
            or_(
                Employee.full_name.ilike(term),
                Employee.email.ilike(term),
                Employee.employee_code.ilike(term),
            )
        )
    if q.country:
        filters.append(Employee.country == q.country.upper())
    if q.department:
        filters.append(Employee.department == q.department)
    if q.job_title:
        filters.append(Employee.job_title == q.job_title)

    total = db.scalar(select(func.count(Employee.id)).where(*filters)) or 0

    sort_col = salary_usd_expr() if q.sort == "salary_usd" else getattr(Employee, q.sort)
    direction = sort_col.desc() if q.order == "desc" else sort_col.asc()
    page_size = max(1, min(q.page_size, MAX_PAGE_SIZE))
    page = max(1, q.page)
    rows = db.scalars(
        select(Employee)
        .where(*filters)
        .order_by(direction, Employee.id)  # id tiebreak => stable pagination
        .offset((page - 1) * page_size)
        .limit(page_size)
    ).all()
    return list(rows), total


def get_employee(db: Session, employee_id: int) -> Employee:
    emp = db.get(Employee, employee_id)
    if emp is None:
        raise NotFoundError(f"Employee {employee_id} not found")
    return emp


def _ensure_email_free(db: Session, email: str, exclude_id: int | None = None) -> None:
    stmt = select(Employee.id).where(Employee.email == email)
    if exclude_id is not None:
        stmt = stmt.where(Employee.id != exclude_id)
    if db.scalar(stmt) is not None:
        raise ConflictError(f"An employee with email {email} already exists")


def _record_salary(db: Session, emp: Employee, reason: str, effective: date | None) -> None:
    db.add(
        SalaryHistory(
            employee=emp,
            salary=emp.salary,
            currency=emp.currency,
            effective_date=effective or date.today(),
            reason=reason,
        )
    )


def create_employee(db: Session, data: EmployeeCreate) -> Employee:
    _ensure_email_free(db, data.email)
    emp = Employee(
        **data.model_dump(),
        currency=currency_for(data.country),
        employee_code="PENDING",
    )
    db.add(emp)
    db.flush()  # assigns id
    emp.employee_code = f"ACME-{emp.id:06d}"
    _record_salary(db, emp, "Initial salary", data.hire_date)
    _commit(db)
    return emp


def update_employee(db: Session, employee_id: int, data: EmployeeUpdate) -> Employee:
    emp = get_employee(db, employee_id)
    changes = data.model_dump(exclude_unset=True)
    new_salary = changes.pop("salary", None)

    if "email" in changes:
        _ensure_email_free(db, changes["email"], exclude_id=emp.id)

    new_country = changes.get("country", emp.country)
    new_currency = currency_for(new_country)
    currency_changes = new_currency != emp.currency

    if currency_changes and new_salary is None:
        raise BusinessRuleError(
            f"Moving to {new_country} changes the currency to {new_currency}; "
            "provide the new salary in that currency"
        )
    if new_salary is not None and not currency_changes:
        raise BusinessRuleError(
            "Use the salary change endpoint to change salary, so a reason is recorded"
        )

    for field, value in changes.items():
        setattr(emp, field, value)
    emp.currency = new_currency
    if currency_changes:
        emp.salary = new_salary
        _record_salary(db, emp, f"Relocation to {new_country}", None)
    _commit(db)
    return emp


def change_salary(db: Session, employee_id: int, data: SalaryChange) -> Employee:
    emp = get_employee(db, employee_id)
    if data.salary == emp.salary:
        raise BusinessRuleError("New salary is the same as the current salary")
    if data.effective_date and data.effective_date < emp.hire_date:
        raise BusinessRuleError("Effective date cannot be before the hire date")
    emp.salary = data.salary
    _record_salary(db, emp, data.reason, data.effective_date)
    _commit(db)
    return emp


def salary_history(db: Session, employee_id: int) -> list[SalaryHistory]:
    get_employee(db, employee_id)
    return list(
        db.scalars(
            select(SalaryHistory)
            .where(SalaryHistory.employee_id == employee_id)
            .order_by(SalaryHistory.effective_date.desc(), SalaryHistory.id.desc())
        )
    )


def delete_employee(db: Session, employee_id: int) -> None:
    emp = get_employee(db, employee_id)
    db.delete(emp)
    _commit(db)


def distinct_values(db: Session, column) -> list[str]:
    return list(db.scalars(select(column).distinct().order_by(column)))


def _commit(db: Session) -> None:
    try:
        db.commit()
    except IntegrityError as exc:  # race on unique email between check and insert
        db.rollback()
        raise ConflictError("Employee violates a uniqueness constraint") from exc
