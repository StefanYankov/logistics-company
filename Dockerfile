FROM gradle:9.4.1-jdk25 AS build

WORKDIR /home/gradle/project

COPY --chown=gradle:gradle build.gradle settings.gradle ./
COPY --chown=gradle:gradle src ./src

RUN gradle bootJar --no-daemon -x test


FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build \
    /home/gradle/project/build/libs/*.jar \
    app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]