# syntax=docker/dockerfile:1
# Builds one service of the multi-module project.
# Usage: docker build --build-arg SERVICE=ticket-service -t supportdesk/ticket-service .

FROM eclipse-temurin:21-jdk AS build
ARG SERVICE
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY common/pom.xml common/
COPY ticket-service/pom.xml ticket-service/
COPY ai-service/pom.xml ai-service/
COPY mcp-server/pom.xml mcp-server/
COPY common common
COPY ${SERVICE} ${SERVICE}
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -pl ${SERVICE} -am package -DskipTests -Dspotless.check.skip=true \
    && cp ${SERVICE}/target/${SERVICE}-*.jar /workspace/app.jar \
    && java -Djarmode=tools -jar /workspace/app.jar extract --layers --launcher --destination /workspace/extracted

FROM eclipse-temurin:21-jre
RUN groupadd --system app && useradd --system --gid app app
WORKDIR /app
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
USER app
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]
