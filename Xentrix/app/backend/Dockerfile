# Offline. Basis xentrix-backend-runtime:offline sudah dimuat dari images/*.tar.
FROM xentrix-backend-runtime:offline
COPY app.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
