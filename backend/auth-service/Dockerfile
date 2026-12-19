# The House Sec — auth-service (build context: repository root)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY backend/ ./backend/
RUN mvn -q -f backend/pom.xml -pl auth-service -am -DskipTests package
FROM eclipse-temurin:21-jre
RUN apt-get update -qq && apt-get install -y -qq --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /build/backend/auth-service/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
