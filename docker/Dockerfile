# Shared by every Java service: build with Maven, run on a small Java 17 image.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# The cache keeps downloaded libraries between services and between retries.
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -q -B -DskipTests -Dmaven.wagon.http.retryHandler.count=5 package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
