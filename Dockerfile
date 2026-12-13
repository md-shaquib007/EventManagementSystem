# Stage 1: Build React SPA frontend (Node 22 Debian glibc required by Vite 8 / Rolldown)
FROM node:22-slim AS frontend-build
WORKDIR /frontend
COPY frontend/package*.json ./
RUN npm install --no-audit --no-fund
COPY frontend/ ./
RUN npm run build && test -f /frontend/dist/index.html

# Stage 2: Bundle frontend static assets into Spring Boot JAR
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY backend/pom.xml .
RUN mvn dependency:go-offline -q || true
COPY backend/src ./src
COPY --from=frontend-build /frontend/dist ./src/main/resources/static/
RUN test -f ./src/main/resources/static/index.html && mvn package -DskipTests -q

# Stage 3: Lightweight runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/ceoms-backend-1.0.0.jar app.jar
RUN mkdir -p /app/uploads
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java -Dserver.port=${PORT:-8080} -jar app.jar"]
