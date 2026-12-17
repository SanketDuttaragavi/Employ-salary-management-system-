"""Runtime configuration, read from environment variables."""

import os
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Settings:
    database_url: str
    static_dir: Path | None
    cors_origins: tuple[str, ...]


def get_settings() -> Settings:
    default_db = Path(__file__).resolve().parent.parent / "salary.db"
    static = os.getenv("STATIC_DIR")
    origins = os.getenv("CORS_ORIGINS", "http://localhost:5173")
    return Settings(
        database_url=os.getenv("DATABASE_URL", f"sqlite:///{default_db}"),
        static_dir=Path(static) if static else None,
        cors_origins=tuple(o.strip() for o in origins.split(",") if o.strip()),
    )
