"""Application factory. `create_app` takes an optional DB URL so tests can inject :memory:."""

from collections.abc import AsyncIterator
from contextlib import asynccontextmanager
from pathlib import Path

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


def create_app(database_url: str | None = None, static_dir: Path | None = None) -> FastAPI:
    settings = get_settings()
    static_dir = static_dir or settings.static_dir
    engine = make_engine(database_url or settings.database_url)
    init_db(engine)

    @asynccontextmanager
    async def lifespan(_: FastAPI) -> AsyncIterator[None]:
        yield
        engine.dispose()  # close pooled connections on shutdown

    app = FastAPI(title="ACME Salary Management", version="0.1.0", lifespan=lifespan)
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

    if static_dir and static_dir.exists():
        _mount_spa(app, static_dir)
    return app


def _mount_spa(app: FastAPI, static_dir: Path) -> None:
    """Serve the built React app; unknown non-API paths fall back to index.html so
    client-side routes (/employees, /insights) survive a page refresh."""
    root = static_dir.resolve()
    if (root / "assets").is_dir():
        app.mount("/assets", StaticFiles(directory=root / "assets"), name="assets")
    index = root / "index.html"

    @app.get("/{path:path}", include_in_schema=False)
    async def spa(path: str):
        if path.startswith("api/"):
            return JSONResponse(status_code=404, content={"detail": "Not Found"})
        candidate = (root / path).resolve()
        if path and candidate.is_file() and root in candidate.parents:  # no path traversal
            return FileResponse(candidate)
        return FileResponse(index)
