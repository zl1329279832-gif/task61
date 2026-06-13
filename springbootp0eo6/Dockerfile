# ============================================================
#  Auction System - Multi-stage Docker build
#  Build:  mvn package (JDK 8 + Maven)
#  Run:    JRE 8 (smaller image)
# ============================================================

# ---------- Stage 1: Build ----------
FROM maven:3.6-jdk-8 AS builder

WORKDIR /build
COPY pom.xml .
# Download dependencies first (layer caching)
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# ---------- Stage 2: Runtime ----------
FROM openjdk:8-jre-slim

LABEL maintainer="auction-dev"
LABEL description="Online Auction System (Spring Boot)"

# Create non-root user
RUN groupadd -r appuser && useradd -r -g appuser -d /app -s /sbin/nologin appuser

WORKDIR /app

# Copy built JAR from builder
COPY --from=builder /build/target/springbootp0eo6-0.0.1-SNAPSHOT.jar app.jar

# Create upload directory for file storage
RUN mkdir -p /app/static/upload && chown -R appuser:appuser /app

USER appuser

# Expose application port
EXPOSE 8080

# JVM options (override via JAVA_OPTS env var)
ENV JAVA_OPTS="-Xms256m -Xmx512m"

# Default profile: prod (override via SPRING_PROFILES_ACTIVE)
ENV SPRING_PROFILES_ACTIVE=prod

HEALTHCHECK --interval=30s --timeout=10s --retries=3 \
    CMD wget -q --spider http://localhost:8080/springbootp0eo6/ || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
