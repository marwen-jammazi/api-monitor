# API Monitor

Uptime and latency monitoring with incident alerts. Java 21, Spring Boot, PostgreSQL, Redis.

## Run locally
Needs JDK 21, Maven and Docker.

    docker compose up -d
    cd backend && mvn spring-boot:run

Then open http://localhost:8080/actuator/health

## Test
    cd backend && mvn verify
