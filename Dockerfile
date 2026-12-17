# One image: build the React UI and the Spring Boot jar, then serve both from one JVM.

FROM node:22-alpine AS ui
WORKDIR /ui
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS api
WORKDIR /api
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
ENV DATABASE_URL="jdbc:sqlite:/data/salary.db?foreign_keys=on&journal_mode=WAL&busy_timeout=5000" \
    STATIC_DIR=/app/static \
    SEED_MODE=if-empty \
    PORT=8000
WORKDIR /app
COPY --from=api /api/target/salary-management.jar ./app.jar
COPY --from=ui /ui/dist ./static
RUN mkdir -p /data && useradd --create-home appuser && chown -R appuser /data /app
USER appuser
EXPOSE 8000
# Seeds 10,000 employees on first boot only (SEED_MODE=if-empty), then serves UI + API.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
