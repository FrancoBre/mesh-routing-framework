FROM maven:3.9.11-eclipse-temurin-21-noble AS dependencies

WORKDIR /build
COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline

FROM dependencies AS build
COPY src ./src
RUN mvn -B -ntp -DskipTests package \
    dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/dependency

FROM dependencies AS test
COPY src ./src
RUN mvn -B -ntp test

FROM eclipse-temurin:21.0.9_10-jre-noble AS runtime

RUN apt-get update \
    && apt-get install --yes --no-install-recommends fontconfig fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 1000 simulator \
    && useradd --uid 1000 --gid simulator --create-home simulator \
    && mkdir --parents /app/lib /config /output \
    && chown simulator:simulator /output

COPY --from=build /build/target/meshroutingframework-1.0-SNAPSHOT.jar /app/app.jar
COPY --from=build /build/target/dependency/ /app/lib/

USER simulator
WORKDIR /output

ENTRYPOINT ["java", "-Djava.awt.headless=true", "-Dlog.level.root=WARN", "-cp", "/app/app.jar:/app/lib/*", "org.ungs.cli.Main"]
