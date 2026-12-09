# Offline. Basis xentrix-backend-runtime:offline sudah dimuat dari images/*.tar.
# app.jar = kelas aplikasi. Library tetap di lib/ dan tidak diulang tiap upgrade.
FROM xentrix-backend-runtime:offline
COPY app.jar /app/app.jar
COPY lib/ /app/lib/
EXPOSE 8080
ENTRYPOINT ["java", "-Dloader.path=/app/lib", "-jar", "/app/app.jar"]
