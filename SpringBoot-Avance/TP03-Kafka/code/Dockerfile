# Image générique : docker build --build-arg MODULE=commandes-service .
FROM maven:3.9-eclipse-temurin-17 AS build
ARG MODULE
WORKDIR /src
COPY ${MODULE}/pom.xml .
RUN mvn -B -q dependency:go-offline
COPY ${MODULE}/src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
