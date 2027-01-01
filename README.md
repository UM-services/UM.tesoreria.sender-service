# UM.tesoreria.sender-service

[![Java](https://img.shields.io/badge/Java-25-red.svg)](https://www.java.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2026.0.0-blue.svg)](https://spring.io/projects/spring-cloud)
[![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F.svg?logo=springsecurity&logoColor=white)](https://spring.io/projects/spring-security)
[![OpenAPI](https://img.shields.io/badge/OpenAPI-3.3.0-lightblue.svg)](https://www.openapis.org/)
[![OpenPDF](https://img.shields.io/badge/OpenPDF-4.0.0-yellow.svg)](https://github.com/LibrePDF/OpenPDF)
[![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-231F20.svg?logo=apachekafka&logoColor=white)](https://kafka.apache.org/)
[![Caffeine](https://img.shields.io/badge/Caffeine-grey.svg)](https://github.com/ben-manes/caffeine)
[![Apache Maven](https://img.shields.io/badge/Apache%20Maven-C71A36.svg?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![JUnit 6](https://img.shields.io/badge/JUnit%206-6.0.3-25A162.svg?logo=junit5&logoColor=white)](https://junit.org/)
[![Docker](https://img.shields.io/badge/Docker-2496ED.svg?logo=docker&logoColor=white)](https://www.docker.com/)
[![Version](https://img.shields.io/badge/Version-3.1.0-success.svg)](https://github.com/UM-services/UM.tesoreria.sender-service/releases)

Servicio encargado del envío de recibos y formularios de pago para la Tesorería de la Universidad de Mendoza.

## Características

- Generación y envío síncrono de recibos de pago (`POST /api/tesoreria/sender/recibo/enviar/{facturacionElectronicaId}`) con `ResultadoEnvioRecibo` estructurado
- Generación de formularios de pago (RapiPago/MercadoPago)
- Validación de emails antes del envío (slice `datos/validacionEmail`, `POST /mailvalidate` de core)
- Soporte para múltiples tipos de chequeras
- Generación y envío de chequeras en lote (bulk)
- Integración con servicios de email
- Generación de PDFs con logos institucionales
- Sistema de deduplicación de mensajes con UUID tracking
- Manejo de pagos y preferencias de pago
- Soporte para múltiples destinatarios de email (personal, institucional, copias)
- Validación y procesamiento de emails de pago
- Validación local de direcciones de email
- Procesamiento asíncrono de chequeras y cuotas vía Kafka (`send-chequera`, `send-cuota`)
- Reclamo idempotente de cada envío en el ledger de core (`/envio/chequera/solicitud`): si la solicitud ya fue enviada, está en curso o no admite más intentos, el evento es un no-op; las omisiones (`SIN_CUOTAS`, `OMITIDA`, `SIN_CORREOS`) y los fallos quedan registrados
- Consumo Kafka por lote chico (`max-poll-records` 10) con commit por registro y `max-poll.interval` amplio, para que un rebalanceo no reenvíe cientos de correos
- Publicación del resultado de cada envío de chequera en `notificacion-resultado` (`enviado`/`error` por `chequeraId`) para eventos legacy sin `solicitudId`, para que core cierre la fila del envío masivo
- Envío de notificaciones genéricas por HTTP (`POST /api/tesoreria/sender/correo/enviar`) y por el topic `send-correo`, con idempotencia por `eventId` y resultado en `notificacion-resultado`
- Impresión del borrador de una chequera (`GET /api/tesoreria/sender/chequera/borrador/{borradorId}`): leyenda y marca de agua `BORRADOR`, número `S/N`, sin código de barras ni datos de pago, y sólo cuotas adeudadas
- Creación al arrancar de los topics propios (`notificacion-resultado`) y de los DLT (`send-chequera.DLT`, `send-cuota.DLT`, `send-correo.DLT`) con particiones y replicación configurables
- Reintentos con backoff y derivación al DLT del topic cuando falla el procesamiento de un evento de Kafka
- Remitente lógico (`CHEQUERA`, `RECIBO`, `NOTIFICACION`) resuelto por el servicio a partir de `app.mail.*`
- Autenticación JWT obligatoria por defecto contra el JWKS de core (`issuer` y `audiences` validados); sólo quedan públicos `/actuator/health`, `/actuator/health/**` y `/error`
- Autorización por permisos efectivos (`sender.chequeras.generar`, `sender.chequeras.enviar`, `sender.recibos.generar`, `sender.recibos.enviar`, `sender.mercadopago.consultar`, `sender.correo.enviar`): `@RequierePermiso` lo resuelve contra `/permisoEfectivo/usuario/{userId}` de core (caché de 60 s) o lo admite para tokens con `ROLE_SERVICE`
- Propagación de `Authorization` en llamadas Feign y, sin request HTTP (Kafka/jobs), JWT de servicio por `client credentials` con audiencia del servicio destino
- Actuator expone sólo `health,info` (probes habilitados, sin detalles) y Swagger/OpenAPI se habilita con `APP_SWAGGER_ENABLED=true`

## Requisitos

- Java 25
- Maven 3.9+
- Docker (opcional)

## Configuración

El servicio requiere las siguientes variables de entorno:

```properties
# Configuración de la aplicación
spring.application.name=um.tesoreria.sender-service
server.port=8080

# Configuración de email (bootstrap.yml)
app.mail.fromchequera=${APP_MAIL_FROMCHEQUERA:}
app.mail.fromrecibo=${APP_MAIL_FROMRECIBO:}
app.mail.fromnotificacion=${APP_MAIL_FROMNOTIFICACION:}
app.mail.host=${APP_MAIL_HOST:}
app.mail.username=${APP_MAIL_USERNAME:}
app.mail.password=${APP_MAIL_PASSWORD:}

# Logging y Swagger (opcional)
app.logging=${APP_LOGGING:info}
springdoc.api-docs.enabled=${APP_SWAGGER_ENABLED:false}
springdoc.swagger-ui.enabled=${APP_SWAGGER_ENABLED:false}

# Seguridad (defaults de SecurityConfiguration)
# app.security.enabled=true
# app.security.jwk-set-uri=http://tesoreria-core-service:8092/api/tesoreria/core/auth/jwks
# app.security.issuer=tesoreria-core
# app.security.audiences=tesoreria,tesoreria-sender-service
# app.core.base-url=http://tesoreria-core-service:8092/api/tesoreria/core
# APP_SERVICE_CLIENT_ID=
# APP_SERVICE_CLIENT_SECRET=

# Configuración de servicios
um.tesoreria.core-service.url=http://core-service:8080

# Configuración de Kafka (bootstrap.yml)
spring.kafka.bootstrap-servers=${SPRING_KAFKA_BOOTSTRAP_SERVERS:kafka:9092}
spring.kafka.consumer.group-id=tesoreria-sender-group
spring.kafka.consumer.auto-offset-reset=latest
spring.kafka.consumer.max-poll-records=${APP_KAFKA_MAX_POLL_RECORDS:10}
spring.kafka.consumer.max-poll-interval-ms=${APP_KAFKA_MAX_POLL_INTERVAL_MS:900000}
spring.kafka.admin.fail-fast=true
spring.kafka.admin.modify-topic-configs=true

# Topics propios del servicio (KafkaTopicsConfiguration)
app.kafka.topics.partitions=${APP_KAFKA_TOPIC_PARTITIONS:1}
app.kafka.topics.replicas=${APP_KAFKA_TOPIC_REPLICAS:1}
```

El consumidor arranca con `auto-offset-reset: latest`: si el grupo no tiene offsets (nuevo o
expirados) no se reenvían correos históricos. Los tests lo sobreescriben a `earliest` en
`src/test/resources/bootstrap.yml` para no perder el evento publicado al arrancar el contexto.

Las factories leen `max-poll-records` (10) y `max-poll-interval-ms` (900000) y confirman cada
registro (`AckMode.RECORD`): un lote de chequeras nunca supera el intervalo de poll y un
rebalanceo no reenvía decenas de correos. El `readTimeout` de Feign por defecto es de 60000 ms
para que un llamado lento al core no agote ese intervalo.

El envío de chequera reclama la solicitud en el ledger de core antes de generar el PDF o enviar
el correo: si la solicitud ya fue enviada, está en curso o no admite más intentos, el evento no
produce efectos y responde con el motivo. Las omisiones (`SIN_CUOTAS`, `OMITIDA`, `SIN_CORREOS`)
y los fallos (`failed`) quedan registrados en el ledger, y el correo exitoso se confirma con
`sent`. Cuando el evento no trae `solicitudId` (legacy o shim REST), el servicio crea la
solicitud y mantiene además el acuse en `notificacion-resultado`.

El servicio declara los topics de los que es dueño y los crea al arrancar con el `KafkaAdmin`
auto-configurado: `notificacion-resultado` y los DLT `send-chequera.DLT`, `send-cuota.DLT` y
`send-correo.DLT` (retención de 14 días). Los topics principales (`send-chequera`, `send-cuota`,
`send-correo`) los declara `tesoreria-core`. `app.kafka.topics.partitions` y
`app.kafka.topics.replicas` deben coincidir con las particiones del topic origen de cada DLT,
porque el `DeadLetterPublishingRecoverer` publica en la misma partición del registro original.
Con `spring.kafka.admin.fail-fast: true` el servicio no arranca si no puede crear o actualizar
sus topics.

Si el procesamiento de un evento falla, la excepción se propaga al `DefaultErrorHandler` de la
factory del listener: el registro se reintenta con backoff y, agotados los intentos, se publica
en el DLT de su topic (`send-chequera.DLT`, `send-cuota.DLT`, `send-correo.DLT`). El listener de
chequera espera 120 s entre intentos con 2 reintentos, porque cada reintento puede reenviar un
correo; el de cuota mantiene 1 s con 3 reintentos.

El descubrimiento por Consul usa `spring.cloud.consul.discovery.query-passing: true`: los clientes
Feign/LoadBalancer sólo resuelven instancias cuyos health checks están en `passing`.

## Construcción

```bash
# Construir con Maven (genera target/um.tesoreria.sender-service.jar)
mvn clean package

# Construir con Docker (la imagen runtime-only copia el JAR ya compilado)
docker build -t um.tesoreria.sender-service .
```

El `Dockerfile` es runtime-only (`eclipse-temurin:25-jre-alpine`) y no compila la aplicación:
espera el JAR en `target/um.tesoreria.sender-service.jar`. En CI los workflows de deploy ejecutan
`mvn -B -Dsurefire.forkCount=2 verify` y pasan el JAR al job de imagen mediante el artefacto
`tesoreria-sender-jar`; en local hay que empaquetar antes de `docker build` (por ejemplo
`mvn -DskipTests package`).

## Ejecución

```bash
# Ejecutar con Java
java -jar target/um.tesoreria.sender-service.jar

# Ejecutar con Docker
docker run -p 8080:8080 um.tesoreria.sender-service
```

## Tests

### Unitarios (Surefire)

```bash
mvn test
```

Incluye tests de casos de uso con Mockito, serialización de DTOs, render de PDFs con OpenPDF y las
reglas de arquitectura (ArchUnit). No levantan infraestructura externa.

Los tests del generador OpenPDF renderizan con los logos institucionales: los PNG deben estar en el
directorio de trabajo (la raíz del repositorio al correr Maven en local); la imagen Docker los copia
junto al JAR para la generación de PDFs en runtime. Surefire usa `surefire.forkCount=1` por defecto
en local y los workflows de CI lo suben a 2 con `-Dsurefire.forkCount=2`.

### Integración (Failsafe)

```bash
mvn verify
```

Corre los `*IT` con infraestructura en proceso (sin Docker ni base de datos):

| Componente | Reemplazo en tests |
|---|---|
| `tesoreria-core-service` / `mercadopago` | **WireMock** (override de `spring.cloud.openfeign.client.config.<contextId>.url`) |
| SMTP | **GreenMail** (servidor SMTP en memoria) |
| Kafka | **`@EmbeddedKafka`** (topics `send-chequera`, `send-cuota`, `send-correo`, `notificacion-resultado`) |
| PDF/QR | directorio temporal + `PdfReader`/`PdfTextExtractor` de OpenPDF |

Cobertura funcional:

- `ChequeraIntegracionIT`: envío completo (PDF, adjunto, logo e imágenes inline, `crear`/`claim`/`sent`
  del ledger), sin cuotas pendientes y descarga de PDF por HTTP.
- `ReciboIntegracionIT`: PDF ORIGINAL + DUPLICADO con QR AFIP, envío síncrono con `ResultadoEnvioRecibo`
  estructurado, registro de `recibo_message_check` sin `PUT` a facturación de core y error permanente sin e-mails.
- `EnlacePagoIntegracionIT`: enlace de MercadoPago en el cuerpo HTML y caso sin e-mails.
- `KafkaChequeraIntegracionIT`: evento publicado al topic **sin `__TypeId__`** (contrato JSON,
  tipo target) y un caso legacy con el header que emitía core; ambos disparan el envío.
- `CuotaIntegracionIT`: recordatorio de cuota por el topic `send-cuota`, con una copia por
  destinatario en GreenMail (personal e institucional) y un único `Message-ID` por envío.
- `NotificacionIntegracionIT`: consumo de `send-correo`, idempotencia por `eventId`, publicación
  del resultado en `notificacion-resultado` y envío directo por `POST /correo/enviar`.

Para correr un IT puntual:

```bash
mvn -Dit.test=ReciboIntegracionIT verify
```

## Documentación

Swagger UI y OpenAPI están deshabilitados por defecto (`APP_SWAGGER_ENABLED=false`). Con
`APP_SWAGGER_ENABLED=true` se habilitan en:
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI: http://localhost:8080/v3/api-docs

### Diagramas de Arquitectura

Los diagramas del proyecto se encuentran en `docs/diagrams/` e incluyen:
- **Arquitectura General** — Componentes del servicio y sus interacciones
- **Diagrama de Secuencia: Envío de Recibo** — Flujo de envío de recibos
- **Diagrama de Secuencia: Procesamiento de Chequera** — Flujo de procesamiento por Kafka
- **Diagrama de Secuencia: Chequera en Lote** — Flujo de generación y envío bulk de chequeras
- **Diagrama de Secuencia: Notificación** — Correo genérico por HTTP y por el topic `send-correo`
- **Diagrama de Despliegue** — Infraestructura y sistemas externos
- **Modelo Entidad-Relación** — Entidades principales del dominio

Estos diagramas se renderizan automáticamente en la documentación generada mediante GitHub Pages y Mermaid.

## Estructura del Proyecto

El servicio sigue **Arquitectura Hexagonal con Vertical Slicing estricto**: un paquete por
capacidad de negocio, con `domain/` puro, `application/` como orquestación y `infrastructure/`
como único lugar con framework.

```
src/
├── main/java/um/tesoreria/sender/
│   ├── SenderApplication.java
│   ├── configuration/                     # Feign + reports.properties + Kafka producer/topics
│   └── hexagonal/
│       ├── shared/                        # Kernel compartido
│       │   ├── domain/model/              # POJOs Lombok (sin frameworks)
│       │   ├── domain/ports/out/          # SenderSettings, DireccionCorreoValidador
│       │   └── infrastructure/            # DTOs de core, mappers, JavaMail local, Ping
│       ├── datos/                         # Adaptadores contra otros servicios
│       │   ├── chequera/                  # ports + ChequeraDatosService + Feign adapters
│       │   ├── borrador/                  # snapshot de impresión de borradores (core) + Feign
│       │   ├── facturacion/
│       │   ├── persona/
│       │   ├── catalogo/
│       │   ├── preferenciaPago/
│       │   └── validacionEmail/
│       ├── gateways/
│       │   └── correo/                    # Puerto/adaptador único de envío SMTP
│       └── procesos/                      # Casos de uso de negocio
│           ├── chequera/                  # PDFs + envío + consumidores Kafka (send-chequera, send-cuota) + ledger de solicitud + resultado en notificacion-resultado
│           ├── recibo/                    # PDF AFIP + envío síncrono
│           ├── enlacePago/                # Enlace MercadoPago por cuota
│           └── notificacion/              # Correo genérico (HTTP + send-correo → notificacion-resultado)
└── test/java/um/tesoreria/sender/
    ├── hexagonal/ArquitecturaHexagonalTest.java
    ├── hexagonal/procesos/…               # Tests de casos de uso (Mockito)
    └── hexagonal/shared/…/DtoSerializationTest.java
```

### Reglas de dependencia

```
infrastructure → application → domain
        todos → shared.domain.model / shared.domain.ports.out
procesos → datos.application.service / gateways.application.service
```

- `domain/` sólo usa `java.*` y Lombok.
- `application/` no importa `infrastructure/`.
- `datos/` no conoce `procesos/` ni `gateways/`; `gateways/` no conoce `datos/` ni `procesos/`.
- `shared/` no conoce ningún slice.
- Estas reglas se verifican automáticamente con **ArchUnit** (`ArquitecturaHexagonalTest`).

Los paths de Feign vigentes, los correos, los PDFs y la configuración (`path.reports`,
`app.testing`, `app.mail.*`) se mantienen. Los endpoints de envío de chequera y cuota responden
`202 Accepted` y publican el evento (`send-chequera` / `send-cuota`) en lugar de enviar en el hilo
HTTP; el envío de recibo es síncrono y responde `200 OK` con `ResultadoEnvioRecibo`.


## Contribución

1. Fork el repositorio
2. Crea una rama para tu feature (`git checkout -b feature/AmazingFeature`)
3. Commit tus cambios (`git commit -m 'feat: add some amazing feature'`)
4. Push a la rama (`git push origin feature/AmazingFeature`)
5. Abre un Pull Request

## Licencia

Este proyecto es privado y confidencial. Todos los derechos reservados.

## Autor ✒️

* **Daniel Quinteros** - *Desarrollo y Documentación*

## Estado de Integración Continua

[![UM.tesoreria.sender-service CI](https://github.com/UM-services/UM.tesoreria.sender-service/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/UM-services/UM.tesoreria.sender-service/actions/workflows/maven.yml)

## Tecnologías

- Java 25
- Spring Boot 4.2.0
- Spring Cloud 2026.0.0
- Kafka
- Spring Mail
- Spring Cloud Consul Discovery
- OpenAPI (Springdoc) 3.3.0
- OpenPDF 4.0.0
- Caffeine (idempotencia de eventos)


```