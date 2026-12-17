"""Application factory. `create_app` takes an optional DB URL so tests can inject :memory:."""

from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse, JSONResponse
from fastapi.staticfiles import StaticFiles

from app.config import get_settings
from app.db import init_db, make_engine, make_session_factory
from app.domain.currency import UnknownCountryError
from app.routers import employees, insights, meta
from app.services.errors import BusinessRuleError, ConflictError, NotFoundError, ServiceError

_STATUS = {NotFoundError: 404, ConflictError: 409, BusinessRuleError: 422}


def create_app(database_url: str | None = None) -> FastAPI:
    settings = get_settings()
    engine = make_engine(database_url or settings.database_url)
    init_db(engine)

    app = FastAPI(title="ACME Salary Management", version="0.1.0")
    app.state.engine = engine
    app.state.session_factory = make_session_factory(engine)

    app.add_middleware(
        CORSMiddleware,
        allow_origins=list(settings.cors_origins),
        allow_methods=["*"],
        allow_headers=["*"],
    )

    @app.exception_handler(ServiceError)
    async def _service_error(_: Request, exc: ServiceError):
        return JSONResponse(status_code=_STATUS.get(type(exc), 400), content={"detail": str(exc)})

    @app.exception_handler(UnknownCountryError)
    async def _unknown_country(_: Request, exc: UnknownCountryError):
        return JSONResponse(status_code=422, content={"detail": str(exc)})

    app.include_router(employees.router)
    app.include_router(insights.router)
    app.include_router(meta.router)

    if settings.static_dir and settings.static_dir.exists():
        _mount_spa(app, settings.static_dir)
    return app


def _mount_spa(app: FastAPI, static_dir) -> None:
    """Serve the built React app; unknown non-API paths fall back to index.html."""
    app.mount("/assets", StaticFiles(directory=static_dir / "assets"), name="assets")
    index = static_dir / "index.html"

    @app.get("/{path:path}", include_in_schema=False)
    async def spa(path: str):
        candidate = static_dir / path
        if path and candidate.is_file() and static_dir in candidate.resolve().parents:
            return FileResponse(candidate)
        return FileResponse(index)
