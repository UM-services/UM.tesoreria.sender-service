# Imagen runtime-only: el JAR se construye una sola vez fuera de Docker.
# En CI se ejecuta `mvn -B verify` en el job de verificación y se descarga su artefacto;
# en local: `mvn -DskipTests package` antes de `docker build`.
FROM eclipse-temurin:25-jre-alpine

RUN apk add --no-cache curl \
    && addgroup -S appgroup \
    && adduser -S appuser -G appgroup

WORKDIR /app

COPY --chown=appuser:appgroup target/um.tesoreria.sender-service.jar ./um.tesoreria.sender-service.jar
COPY --chown=appuser:appgroup marca_etec.png marca_um.png marca_um_65.png medio_pago_1.png medio_pago_2.png ./

USER appuser

ENTRYPOINT ["java", "-jar", "um.tesoreria.sender-service.jar"]
