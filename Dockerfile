# HomeSecure: un solo servicio que entrega la API y el frontend (repositorio front_proyecto).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app/back_proyecto

# Las dependencias se descargan en una capa aparte para reconstruir más rápido.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

ADD https://github.com/Loa001/front_proyecto/archive/refs/heads/main.tar.gz /tmp/front.tar.gz
RUN mkdir -p /app/front_proyecto && tar -xzf /tmp/front.tar.gz --strip-components=1 -C /app/front_proyecto

COPY src src
RUN mvn -q -B clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home homesecure
COPY --from=build /app/back_proyecto/target/homesecure-0.0.1-SNAPSHOT.jar app.jar
USER homesecure

# Ajustes para instancias pequeñas (el plan gratuito de Render tiene 512 MB).
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC -Xss512k"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
