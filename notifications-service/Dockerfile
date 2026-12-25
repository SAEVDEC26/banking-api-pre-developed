# syntax=docker/dockerfile:1

# Etapa 1: compilar con JDK y Maven Wrapper. Nada de esta etapa viaja a la imagen final.
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /src
COPY . .
# La caché de Maven la comparten las imágenes de todos los servicios: cada dependencia se descarga una vez.
# sed quita los fines de línea CRLF de Windows. Las pruebas se ejecutan antes, fuera de la imagen.
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -q -B -DskipTests package

# Etapa 2: solo JRE y el JAR, con un usuario sin privilegios.
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S -G app app
COPY --from=build --chown=app:app /src/target/*.jar app.jar
USER app
EXPOSE 8084
# Perfil por defecto de cualquier contenedor; se sobrescribe al ejecutar.
# Ningún secreto aquí: las credenciales y las claves llegan por variables de entorno.
ENV SPRING_PROFILES_ACTIVE=docker \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0"
# Docker marca el contenedor healthy o unhealthy según la readiness (Alpine trae wget, no curl).
HEALTHCHECK --interval=10s --timeout=5s --start-period=40s --retries=6 \
  CMD wget -qO- http://127.0.0.1:8084/actuator/health/readiness > /dev/null || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
