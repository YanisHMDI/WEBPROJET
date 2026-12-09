# Image générique pour les trois micro-services (comme au TP3) :
#   docker build --build-arg MODULE=service-philosophe -t philo/service-philosophe .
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
# dans les conteneurs, les trois services écoutent sur 8080 (SERVER_PORT dans docker-compose.yml et kubernetes/)
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
