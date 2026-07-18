# Build context must be the project root
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app
COPY pom.xml ./pom.xml
COPY services/notification-service/pom.xml services/notification-service/pom.xml
COPY services/notification-service/src     services/notification-service/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn install -N -DskipTests -q && \
    mvn -pl services/notification-service clean package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache curl && addgroup -S spring && adduser -S spring -G spring
WORKDIR /app
COPY --from=builder /app/services/notification-service/target/*.jar app.jar
RUN chown spring:spring app.jar
USER spring
EXPOSE 8086
HEALTHCHECK --interval=30s --timeout=10s --retries=5 \
  CMD curl -f http://localhost:8086/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
