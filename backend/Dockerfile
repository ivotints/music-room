# Multi-stage build using official Gradle image (no committed gradle-wrapper.jar required)
FROM gradle:8.14-jdk21 AS builder
WORKDIR /app
ENV GRADLE_USER_HOME=/root/.gradle

COPY settings.gradle.kts build.gradle.kts ./
COPY src ./src

# Persistent Gradle cache mount avoids re-downloading dependencies on every rebuild
RUN --mount=type=cache,target=/root/.gradle gradle --no-daemon bootJar -x test

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app

COPY --from=builder /app/build/libs/*.jar /app/app.jar
RUN chown -R app:app /app

USER app
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --retries=6 --start-period=25s \
  CMD wget -qO- http://127.0.0.1:8080/api/v1/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
