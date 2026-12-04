# Étape 1 : compilation avec Maven (l'image finale n'a pas besoin de Maven ni du JDK)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Étape 2 : image d'exécution légère, avec seulement le JRE et le jar
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/target/hello-service.jar app.jar
# documente le port écouté DANS le conteneur (ne publie rien sur la machine hôte)
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
