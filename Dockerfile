# ---------- Stage 1: build the jar with Maven + JDK 25 ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace

# Copy only pom.xml first so the dependency layer is cached between builds
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Then copy the source code and build (tests run in the CI pipeline, not here)
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Stage 2: small runtime image with only the JRE ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

# Run as a non-root user
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /workspace/target/*.jar /app/app.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
