# syntax=docker/dockerfile:1

# Etapa 1: compilar con JDK y Maven Wrapper. Nada de esta etapa viaja a la imagen final.
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /src
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Capa de dependencias: se reutiliza de la caché mientras pom.xml no cambie.
# sed quita los fines de línea CRLF de Windows; chmod devuelve el permiso de ejecución.
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src/ src/
# Las pruebas (incluidas las de Testcontainers) se ejecutan antes, fuera de la imagen.
RUN ./mvnw -q -B -DskipTests package

# Etapa 2: solo JRE y el JAR, con un usuario sin privilegios.
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S -G app app
COPY --from=build --chown=app:app /src/target/*.jar app.jar
USER app
EXPOSE 8080
# Perfil por defecto de cualquier contenedor (JSON, 0.0.0.0, SMTP); se sobrescribe al ejecutar.
# Ningún secreto aquí: la base, las credenciales y JWT_SECRET llegan por variables de entorno.
ENV SPRING_PROFILES_ACTIVE=docker \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0"
# Docker marca el contenedor healthy o unhealthy según la readiness (Alpine trae wget, no curl).
HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health/readiness > /dev/null || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
