# Stage 1: Build Spring Boot JAR (Java 21)
FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Runtime JRE 21 + Unicode fonts for Vietnamese PDF export
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN apt-get update && \
    apt-get install -y --no-install-recommends fonts-liberation fonts-dejavu-core curl tzdata && \
    rm -rf /var/lib/apt/lists/*

ENV TZ=Asia/Ho_Chi_Minh

COPY --from=builder /build/target/*.jar /app/app.jar
RUN mkdir -p /app/uploads/images

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
