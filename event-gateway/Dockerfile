FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml ./pom.xml
COPY event-gateway ./event-gateway
COPY account-service ./account-service
RUN mvn -q -pl event-gateway -am -DskipTests package
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/event-gateway/target/event-gateway-1.0.0.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
