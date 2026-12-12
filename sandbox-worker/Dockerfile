FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw
COPY src src
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk add --no-cache docker-cli
COPY docker/seccomp-jvm21.json /app/seccomp-jvm21.json
COPY --from=build /app/target/algoviz-sandbox-worker-*.jar worker.jar
ENV SANDBOX_SECCOMP_PROFILE=/app/seccomp-jvm21.json
ENTRYPOINT ["java", "-jar", "worker.jar"]
