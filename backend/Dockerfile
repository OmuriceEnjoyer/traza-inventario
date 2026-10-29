# Imagen del backend de Traza para Render.
#
# Dos etapas: la primera compila con Maven y la segunda se queda solo con el
# .jar y un JRE. La de compilacion pesa ~800 MB y no llega al despliegue.

# --- 1. Compilar -----------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# El pom primero y las dependencias aparte: mientras el pom no cambie, Docker
# reutiliza esta capa y un cambio de codigo no vuelve a bajar medio Maven
# Central.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Las pruebas las corre el CI en cada push; repetirlas aqui solo alarga el
# despliegue.
RUN mvn -B -q clean package -DskipTests

# --- 2. Ejecutar -----------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Usuario sin privilegios: si alguien se cuela por la aplicacion, se cuela
# como "traza", no como root.
RUN addgroup -S traza && adduser -S -G traza traza

COPY --from=build /build/target/*.jar app.jar
RUN chown traza:traza app.jar
USER traza

# La JVM tiene que caber en el medio giga del plan gratuito de Render (D37).
#   MaxRAMPercentage=65  deja ~330 MB de heap y el resto para metaspace,
#                        hilos y el propio contenedor.
#   UseSerialGC          un solo hilo de GC: en medio giga y un vCPU, los GC
#                        paralelos gastan mas de lo que ahorran.
#   Xss512k              ~200 hilos de Tomcat a mitad de pila.
#   TieredStopAtLevel=1  solo compilador C1: arranca antes y gasta menos
#                        memoria de codigo. Se pierde pico de rendimiento, que
#                        a esta escala no se nota.
#   ExitOnOutOfMemoryError  mejor morir y que Render reinicie que quedarse
#                        vivo sin memoria respondiendo a medias.
# Render puede sobreescribir esta variable si algun dia hay mas memoria.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC -Xss512k \
-XX:MaxMetaspaceSize=128m -XX:ReservedCodeCacheSize=64m \
-XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError \
-Duser.timezone=America/Lima"

# Informativo: en Render manda la variable PORT, que application.properties ya lee.
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
