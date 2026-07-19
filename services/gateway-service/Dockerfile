# Build context must be the project root: docker build -f services/gateway-service/Dockerfile .
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app
COPY pom.xml ./pom.xml
# Copy all service POMs so Maven can validate the multi-module structure with -N
COPY services/auth-service/pom.xml         services/auth-service/pom.xml
COPY services/user-service/pom.xml         services/user-service/pom.xml
COPY services/gateway-service/pom.xml      services/gateway-service/pom.xml
COPY services/policy-service/pom.xml       services/policy-service/pom.xml
COPY services/audit-service/pom.xml        services/audit-service/pom.xml
COPY services/notification-service/pom.xml services/notification-service/pom.xml
# Copy only this service's source
COPY services/gateway-service/src services/gateway-service/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn install -N -DskipTests -q && \
    mvn -pl services/gateway-service clean package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache curl && addgroup -S spring && adduser -S spring -G spring
WORKDIR /app
COPY --from=builder /app/services/gateway-service/target/*.jar app.jar
RUN chown spring:spring app.jar
USER spring
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=10s --retries=5 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
