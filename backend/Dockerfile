# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN groupadd --system gradeflow && useradd --system --gid gradeflow --home-dir /app gradeflow
COPY --from=build --chown=gradeflow:gradeflow /workspace/target/gradeflow-1.0.0.jar /app/app.jar
USER gradeflow
EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
