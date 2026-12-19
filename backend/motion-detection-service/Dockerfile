# The House Sec — motion-detection-service (build context: repository root)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY backend/ ./backend/
RUN mvn -q -f backend/pom.xml -pl motion-detection-service -am -DskipTests package
FROM eclipse-temurin:21-jre
# ffmpeg/ffprobe: stream validation (discovery) and recording/concat (recording)
RUN apt-get update -qq && apt-get install -y -qq --no-install-recommends ffmpeg curl \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /build/backend/motion-detection-service/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
