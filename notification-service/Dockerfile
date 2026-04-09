# Build stage — context must be project root
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app
COPY gradle/ gradle/
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY common/build.gradle.kts common/build.gradle.kts
COPY common/src/ common/src/
COPY notification-service/build.gradle.kts notification-service/build.gradle.kts
RUN ./gradlew :common:dependencies --no-daemon
COPY notification-service/src/ notification-service/src/
RUN ./gradlew :notification-service:bootJar --no-daemon

# Runtime stage
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
COPY --from=builder /app/notification-service/build/libs/*.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]

# Development stage
FROM eclipse-temurin:21-jdk-alpine AS development
WORKDIR /app
COPY gradle/ gradle/
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY common/build.gradle.kts common/build.gradle.kts
COPY common/src/ common/src/
COPY notification-service/build.gradle.kts notification-service/build.gradle.kts
RUN ./gradlew :common:dependencies --no-daemon
EXPOSE 8085 5005
ENTRYPOINT ["./gradlew", ":notification-service:bootRun", \
            "--args=--spring.profiles.active=local", \
            "-Dorg.gradle.jvmargs=-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"]
