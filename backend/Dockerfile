# Stage 1: build the jar (context is the repo root, because the build needs api/openapi.yaml)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY api api
COPY backend/pom.xml backend/pom.xml
COPY backend/src backend/src
RUN mvn -f backend/pom.xml package -DskipTests

# Stage 2: only Java and the jar
FROM eclipse-temurin:21-jre
COPY --from=build /app/backend/target/backend-0.0.1-SNAPSHOT.jar /app.jar
# Keep the heap small enough for Render's 512 MB
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "/app.jar"]
