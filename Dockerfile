# --- Frontend build ---
FROM node:22-alpine AS frontend
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json* ./
RUN npm install
COPY frontend/ ./
RUN npm run build

# --- Backend build ---
FROM maven:3.9.9-eclipse-temurin-17 AS backend
WORKDIR /workspace
COPY backend/pom.xml .
COPY backend/src ./src
COPY --from=frontend /app/dist ./src/main/resources/static
RUN mvn -q -DskipTests package \
 && cp target/backend-*.jar /workspace/app.jar

# --- Runtime ---
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN mkdir -p /app/uploads/avatars
COPY --from=backend /workspace/app.jar /app/app.jar
ENV SERVER_PORT=8080
EXPOSE 8080
ENTRYPOINT ["java","-XX:+UseContainerSupport","-jar","/app/app.jar"]
