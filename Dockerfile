# One image: build the React UI, then serve it and the API from FastAPI.

FROM node:22-alpine AS ui
WORKDIR /ui
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM python:3.13-slim
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 \
    DATABASE_URL=sqlite:////data/salary.db \
    STATIC_DIR=/app/static \
    PORT=8000
WORKDIR /app
COPY backend/requirements.txt ./
RUN pip install --no-cache-dir -r requirements.txt
COPY backend/app ./app
COPY --from=ui /ui/dist ./static
RUN mkdir -p /data && useradd --create-home appuser && chown -R appuser /data /app
USER appuser
EXPOSE 8000
# Seed 10k employees on first boot only (idempotent), then serve.
CMD python -m app.seed --if-empty && \
    uvicorn --factory app.main:create_app --host 0.0.0.0 --port ${PORT}
