from typing import Annotated, Literal

from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.orm import Session

from app.deps import get_db
from app.schemas import (
    EmployeeCreate,
    EmployeeOut,
    EmployeePage,
    EmployeeUpdate,
    SalaryChange,
    SalaryHistoryOut,
    SortField,
)
from app.services import employees as svc

router = APIRouter(prefix="/api/employees", tags=["employees"])
DB = Annotated[Session, Depends(get_db)]


@router.get("", response_model=EmployeePage)
def list_employees(
    db: DB,
    search: str | None = None,
    country: str | None = None,
    department: str | None = None,
    job_title: str | None = None,
    sort: SortField = "full_name",
    order: Literal["asc", "desc"] = "asc",
    page: Annotated[int, Query(ge=1)] = 1,
    page_size: Annotated[int, Query(ge=1, le=svc.MAX_PAGE_SIZE)] = 25,
):
    q = svc.EmployeeQuery(search, country, department, job_title, sort, order, page, page_size)
    items, total = svc.list_employees(db, q)
    return EmployeePage(
        items=[EmployeeOut.model_validate(e) for e in items],
        total=total,
        page=page,
        page_size=page_size,
    )


@router.post("", response_model=EmployeeOut, status_code=status.HTTP_201_CREATED)
def create_employee(db: DB, body: EmployeeCreate):
    return svc.create_employee(db, body)


@router.get("/{employee_id}", response_model=EmployeeOut)
def get_employee(db: DB, employee_id: int):
    return svc.get_employee(db, employee_id)


@router.patch("/{employee_id}", response_model=EmployeeOut)
def update_employee(db: DB, employee_id: int, body: EmployeeUpdate):
    return svc.update_employee(db, employee_id, body)


@router.delete("/{employee_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_employee(db: DB, employee_id: int):
    svc.delete_employee(db, employee_id)


@router.post("/{employee_id}/salary", response_model=EmployeeOut)
def change_salary(db: DB, employee_id: int, body: SalaryChange):
    return svc.change_salary(db, employee_id, body)


@router.get("/{employee_id}/salary-history", response_model=list[SalaryHistoryOut])
def salary_history(db: DB, employee_id: int):
    return svc.salary_history(db, employee_id)
