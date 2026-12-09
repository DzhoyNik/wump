FROM eclipse-temurin:21-jre-jammy

WORKDIR /app
RUN groupadd --system --gid 10001 wump \
    && useradd --system --uid 10001 --gid wump --no-create-home wump \
    && install -d -o wump -g wump /app/data /app/logs

COPY target/app.jar ./

USER wump

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
