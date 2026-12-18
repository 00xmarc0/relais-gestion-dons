FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY . .
RUN mvn -B -T 2 package
FROM eclipse-temurin:17-jre
ARG MODULE
WORKDIR /app
COPY --from=build /src/${MODULE}/target/${MODULE}-1.0.0.jar /app/application.jar
ENTRYPOINT ["java","-XX:MaxRAMPercentage=65","-XX:ActiveProcessorCount=2","-jar","/app/application.jar"]
