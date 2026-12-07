FROM maven:3.9.11-eclipse-temurin-21 AS service-build
WORKDIR /workspace
COPY pom.xml ./
COPY src/main/ src/main/
RUN mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=service-build /workspace/target/*.jar review-sync-service.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "review-sync-service.jar"]
