from typing import Annotated

from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.deps import get_db
from app.models import Employee
from app.services import insights as svc

router = APIRouter(prefix="/api/insights", tags=["insights"])
DB = Annotated[Session, Depends(get_db)]
CountryParam = Annotated[str | None, Query(min_length=2, max_length=2)]


@router.get("/overview", response_model=svc.Overview)
def overview(db: DB):
    return svc.overview(db)


@router.get("/by-country", response_model=list[svc.CountryStats])
def by_country(db: DB):
    return svc.by_country(db)


@router.get("/by-job-title", response_model=list[svc.GroupStats])
def by_job_title(db: DB, country: CountryParam = None):
    return svc.by_group(db, Employee.job_title, country)


@router.get("/by-department", response_model=list[svc.GroupStats])
def by_department(db: DB, country: CountryParam = None):
    return svc.by_group(db, Employee.department, country)


@router.get("/distribution", response_model=svc.Distribution)
def distribution(db: DB, country: CountryParam = None):
    return svc.distribution(db, country)
