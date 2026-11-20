FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -DskipTests package \
 && cp target/motokredit-backend-*.jar /tmp/app.jar

FROM eclipse-temurin:21-jre
# postgresql-client menyediakan pg_dump/psql untuk Backup & Restore in-app (Phase 2+).
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl tzdata postgresql-client python3 python3-pip \
 && pip3 install --break-system-packages --no-cache-dir torch --index-url https://download.pytorch.org/whl/cpu pillow \
 && rm -rf /var/lib/apt/lists/*
ENV TZ=Asia/Jakarta
ENV FOTO_MODEL_PYTHON=python3
ENV FOTO_MODEL_SCRIPT=/opt/xentrix/foto_agunan.py
WORKDIR /app
COPY --from=build /tmp/app.jar /app/app.jar
COPY src/main/resources/model-ai/foto_agunan.py /opt/xentrix/foto_agunan.py
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
