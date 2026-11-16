# Étape 1 : compilation de tous les modules Maven dans un conteneur (JDK 21).
# Aucun JDK n'est nécessaire sur la machine hôte.
# Cette étape ne dépend pas de SERVICE_NAME : elle est construite une seule fois
# puis réutilisée (cache Docker) par les 5 services.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Copier d'abord les pom.xml pour mettre en cache le téléchargement des dépendances
COPY pom.xml .
COPY common/pom.xml common/
COPY auth-service/pom.xml auth-service/
COPY member-service/pom.xml member-service/
COPY finance-service/pom.xml finance-service/
COPY event-service/pom.xml event-service/
COPY messaging-service/pom.xml messaging-service/
RUN --mount=type=cache,target=/root/.m2 mvn -q -B dependency:go-offline -DexcludeArtifactIds=common || true

# Puis le code source et la compilation
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -q -B -DskipTests package

# Étape 2 : image d'exécution légère (JRE 21)
FROM eclipse-temurin:21-jre
WORKDIR /app

# L'argument qui détermine quel service lancer
ARG SERVICE_NAME

COPY --from=build /build/${SERVICE_NAME}/target/*.jar /tmp/jars/
RUN JAR_FILE=$(ls /tmp/jars/*.jar | grep -v '.original' | head -1) && \
    cp "$JAR_FILE" /app/app.jar && \
    rm -rf /tmp/jars

ENTRYPOINT ["java", "-jar", "app.jar"]
