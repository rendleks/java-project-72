FROM eclipse-temurin:27-jdk AS build

WORKDIR /app

# Wrapper и описание сборки идут отдельным слоем, чтобы зависимости
# кешировались, пока build.gradle.kts не меняется.
COPY gradlew settings.gradle.kts build.gradle.kts gradle.lockfile ./
COPY gradle ./gradle
RUN ./gradlew --no-daemon dependencies > /dev/null

COPY src ./src
RUN ./gradlew --no-daemon installDist -x test

FROM eclipse-temurin:27-jre

WORKDIR /app

EXPOSE 3000
