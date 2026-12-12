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
RUN addgroup -S algoviz && adduser -S algoviz -G algoviz
COPY --from=build /app/target/*.jar app.jar
USER algoviz
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
