# Multi-stage build producing a single Cloud Run-ready image:
# React build is baked into the Spring Boot jar's static resources.

FROM node:22-alpine AS ui
WORKDIR /ui
COPY frontend/package*.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline || true
COPY backend/src ./src
COPY --from=ui /ui/dist ./src/main/resources/static
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/job-search-companion-*.jar app.jar
# Cloud Run injects PORT; application.yml reads it (defaults to 8080).
# Set SPRING_PROFILES_ACTIVE=postgres plus DB_URL/DB_USER/DB_PASSWORD
# (e.g. Cloud SQL) and ANTHROPIC_API_KEY for live AI tailoring.
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
