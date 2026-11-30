FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B package org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
COPY --from=build /app/target/dependency ./lib
CMD ["java", "-cp", "app.jar:lib/*", "com.campusflow.Main"]