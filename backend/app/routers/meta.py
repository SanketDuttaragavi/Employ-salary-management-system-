from typing import Annotated

from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session

from app.deps import get_db
from app.domain.currency import COUNTRIES, FX_RATES_AS_OF
from app.models import Employee
from app.schemas import CountryOut, MetaOut
from app.services.employees import distinct_values

router = APIRouter(prefix="/api", tags=["meta"])


@router.get("/meta", response_model=MetaOut)
def meta(db: Annotated[Session, Depends(get_db)]):
    countries = sorted(COUNTRIES.values(), key=lambda c: c.name)
    return MetaOut(
        countries=[CountryOut(**c.__dict__) for c in countries],
        departments=distinct_values(db, Employee.department),
        job_titles=distinct_values(db, Employee.job_title),
        fx_rates_as_of=FX_RATES_AS_OF,
    )


@router.get("/health")
def health():
    return {"status": "ok"}
