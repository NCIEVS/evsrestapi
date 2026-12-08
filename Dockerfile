ARG BUILDPLATFORM

# Build the deployable WAR with Java 25 (matches the build.gradle toolchain and the
# Gradle 9.3.0 wrapper). The WAR is platform-independent, so build natively on the host.
FROM --platform=$BUILDPLATFORM gradle:9.3.0-jdk25 AS gradle-build

WORKDIR /workspace

COPY --chown=gradle:gradle build.gradle settings.gradle gradle.properties ./

COPY --chown=gradle:gradle src/main ./src/main
COPY --chown=gradle:gradle evsrestapi-core ./evsrestapi-core
RUN gradle --no-daemon bootWar -x test -x javadoc

# Run only the packaged application as an unprivileged user.
FROM eclipse-temurin:25-jre-noble

WORKDIR /app

# Apply OS security updates not yet in the base image.
RUN apt-get update \
    && apt-get upgrade -y --no-install-recommends \
    && rm -rf /var/lib/apt/lists/*

RUN groupadd --system evsapi \
    && useradd --system --gid evsapi --home-dir /app --shell /usr/sbin/nologin evsapi

COPY --from=gradle-build --chown=evsapi:evsapi \
    /workspace/build/libs/evsrestapi-*.war /app/evsrestapi.war

USER evsapi

EXPOSE 8082

# Exec form so java is PID 1 and receives SIGTERM from `docker stop`.
ENTRYPOINT ["java", "-jar", "/app/evsrestapi.war"]
