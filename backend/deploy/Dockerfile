FROM maven:3.9-eclipse-temurin-21 AS build
# The Node distribution fetched by Kotlin/Wasm needs libatomic on Linux.
RUN apt-get update && apt-get install -y --no-install-recommends libatomic1 && rm -rf /var/lib/apt/lists/*
WORKDIR /src
COPY . .
ARG SKIP_TESTS=false
RUN --mount=type=cache,target=/root/.m2/repository,sharing=locked \
    --mount=type=cache,target=/root/.gradle,sharing=locked \
    mvn -B -ntp -f backend/pom.xml -Peditor -DskipTests=$SKIP_TESTS clean verify

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/backend/webapp/target/*-exec.jar /app/timesheet.jar
ARG REVISION
LABEL org.opencontainers.image.revision=$REVISION
ENV HOME=/tmp
USER 10001:10001
ENTRYPOINT ["java","-jar","/app/timesheet.jar"]
