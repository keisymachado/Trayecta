# Despliegue de Trayecta (web + API) con base de datos H2 en memoria.
# Paso 1: compilar el backend con Maven
FROM maven:3.9-eclipse-temurin-21 AS compilar
WORKDIR /src
COPY backend/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY backend/src ./src
RUN mvn -q -B -DskipTests package

# Paso 2: imagen liviana solo para correr
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=compilar /src/target/*.jar app.jar
COPY data/catalogo ./data/catalogo
COPY data/piloto ./data/piloto
COPY data/sinteticos ./data/sinteticos
COPY frontend ./frontend
ENV SPRING_PROFILES_ACTIVE=h2 \
    TRAYECTA_DATOS=/app/data \
    TRAYECTA_FRONTEND=/app/frontend/ \
    JAVA_TOOL_OPTIONS="-Xmx350m -XX:+UseSerialGC"
EXPOSE 8080
# Render indica el puerto en la variable PORT
CMD ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]
