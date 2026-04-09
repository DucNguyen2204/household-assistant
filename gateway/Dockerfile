# Build stage
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app
COPY gradle/ gradle/
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY common/build.gradle.kts common/build.gradle.kts
COPY common/src common/src
COPY gateway/build.gradle.kts gateway/build.gradle.kts
RUN ./gradlew :gateway:dependencies --no-daemon
COPY gateway/src gateway/src
RUN ./gradlew :gateway:bootJar --no-daemon

# Runtime stage
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
COPY --from=builder /app/gateway/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

# Development stage
FROM eclipse-temurin:21-jdk-alpine AS development
WORKDIR /app
COPY gradle/ gradle/
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY common/build.gradle.kts common/build.gradle.kts
COPY common/src common/src
COPY gateway/build.gradle.kts gateway/build.gradle.kts
RUN ./gradlew :gateway:dependencies --no-daemon
COPY gateway/src gateway/src
EXPOSE 8080 5005
ENTRYPOINT ["./gradlew", ":gateway:bootRun", \
            "-Dorg.gradle.jvmargs=-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"]
