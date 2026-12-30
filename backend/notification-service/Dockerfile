# Multi-stage build. Build context MUST be the backend/ root (common-lib is a
# sibling module):  docker build -f notification-service/Dockerfile -t getmytix/notification-service .
# WHY multi-stage: the final image contains only a JRE + the jar (~200MB),
# not Maven, sources and the local repository (~800MB+ and a bigger attack surface).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY . .
# -pl builds this module, -am also builds what it depends on (parent + common-lib).
RUN mvn -pl notification-service -am package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Run as a non-root user: if the app is compromised, the attacker is not root.
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring
COPY --from=build /build/notification-service/target/*.jar app.jar
EXPOSE 8085
# JAVA_OPTS lets ops tune heap per environment without rebuilding the image.
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
