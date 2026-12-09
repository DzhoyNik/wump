FROM eclipse-temurin:21-jre-jammy

WORKDIR /app
RUN groupadd --system --gid 10001 wump \
    && useradd --system --uid 10001 --gid wump --no-create-home wump \
    && install -d -o wump -g wump /app/data /app/logs

COPY target/app.jar ./
COPY scripts/init-db.sh scripts/init.sql ./scripts/

USER wump
RUN --mount=type=bind,source=target/h2.jar,target=/tmp/wump-h2.jar \
    WUMP_H2_JAR=/tmp/wump-h2.jar bash ./scripts/init-db.sh

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
