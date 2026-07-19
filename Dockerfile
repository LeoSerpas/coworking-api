# Etapa 1: compilar el proyecto con Maven + JDK completo.
# Esta imagen es pesada (~600MB+), pero NUNCA se publica ni se ejecuta
# directamente - solo se usa para generar el .jar.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copiamos primero SOLO el pom.xml y descargamos dependencias.
# Truco de cache de Docker: mientras no cambie el pom.xml, esta capa se
# reutiliza en builds futuros y no vuelve a descargar todo internet cada
# vez que cambias una linea de codigo.
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# Etapa 2: imagen final "distroless" - sin shell, sin gestor de paquetes,
# sin utilidades de sistema operativo, solo el runtime minimo de Java.
# Reduce drasticamente la superficie de vulnerabilidades comparado con
# una imagen Alpine/Ubuntu completa. La variante "nonroot" ademas ya
# corre como usuario sin privilegios por defecto (resuelve S6471 sin
# configuracion adicional).
FROM gcr.io/distroless/java21-debian12:nonroot
WORKDIR /app
COPY --from=build --chown=nonroot:nonroot /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-Duser.timezone=America/El_Salvador", "-jar", "app.jar"]