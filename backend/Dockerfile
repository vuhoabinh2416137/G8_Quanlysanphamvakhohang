# Multi-stage Dockerfile for G8 Internal WMS Backend (Spring Boot 3 / Java 17)
FROM maven:3.9.9-eclipse-temurin-17-alpine AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S wms && adduser -S wms -G wms
COPY --chown=wms:wms --from=builder /build/target/warehouse-app.jar /app/warehouse-app.jar

USER wms
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/api/v1/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/warehouse-app.jar"]
