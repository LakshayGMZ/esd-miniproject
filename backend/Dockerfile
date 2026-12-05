FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /build

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src src
RUN ./mvnw -B -DskipTests package \
    && cp target/project-0.0.1-SNAPSHOT.jar target/app.jar

FROM eclipse-temurin:27-jre
WORKDIR /app

ENV SPRING_PROFILES_ACTIVE=prod
COPY --from=build --chown=10001:10001 /build/target/app.jar /app/app.jar
USER 10001:10001

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
