ARG BUILDPLATFORM

# Package the Spring Boot WAR with Java 25 (matches the build.gradle toolchain and the
# Gradle 9.3.0 wrapper). The WAR is platform-independent, so build natively on the host.
FROM --platform=$BUILDPLATFORM gradle:9.3.0-jdk25 AS gradle-build

WORKDIR /workspace

COPY --chown=gradle:gradle build.gradle settings.gradle gradle.properties ./

COPY --chown=gradle:gradle src/main ./src/main
COPY --chown=gradle:gradle evsrestapi-core ./evsrestapi-core
RUN gradle --no-daemon bootWar -x test -x javadoc

# Run the Linux deployment image as an unprivileged user.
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

# Fixed container port; remap with `docker run -p <host-port>:8080`.
EXPOSE 8080

# Exec form so java is PID 1 and receives SIGTERM from `docker stop`.
# server.port is pinned here so environment/profile settings cannot move the container port.
ENTRYPOINT ["java", "-Dserver.port=8080", "-jar", "/app/evsrestapi.war"]
