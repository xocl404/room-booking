# syntax=docker/dockerfile:1
FROM maven:3.9.16-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

COPY pom.xml .
COPY events/pom.xml events/pom.xml
COPY gateway/pom.xml gateway/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY booking-service/pom.xml booking-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml
RUN --mount=type=cache,target=/root/.m2 mvn -q -pl notification-service -am dependency:go-offline

COPY events/src events/src
COPY notification-service/src notification-service/src
RUN --mount=type=cache,target=/root/.m2 mvn -q -pl notification-service -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache curl \
    && addgroup -S roombooking \
    && adduser -S roombooking -G roombooking
WORKDIR /app
COPY --from=build /workspace/notification-service/target/notification-service-*.jar app.jar
USER roombooking
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
