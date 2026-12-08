# Stage 1: Build RideIQ JAR
FROM maven:3.9.11-eclipse-temurin-21-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests clean package

# Stage 2: Lightweight JRE Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S rideiq && adduser -S rideiq -G rideiq
COPY --from=builder /app/target/rideiq-1.0.0.jar /app/app.jar
RUN mkdir -p /app/uploads/receipts && chown -R rideiq:rideiq /app
USER rideiq

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
