# Stage 1: Build
FROM maven:3.9-eclipse-temurin-21-alpine AS builder

WORKDIR /app

# Copy POM first for dependency caching
COPY pom.xml .
RUN mvn dependency:go-offline -B -Dmaven.repo.local=/app/.m2

# Copy source and build
COPY src ./src
RUN mvn clean package -DskipTests -B -Dmaven.repo.local=/app/.m2

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-alpine

# Install curl for healthcheck
RUN apk add --no-cache curl

# Create non-root user
RUN addgroup -S spring && adduser -S spring -G spring

WORKDIR /app

# Copy artifact from builder
COPY --from=builder /app/target/*.jar app.jar

# Set ownership
RUN chown spring:spring /app/app.jar

USER spring

EXPOSE 8082

HEALTHCHECK --interval=15s --timeout=10s --retries=5 \
  CMD curl -f http://localhost:8082/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
