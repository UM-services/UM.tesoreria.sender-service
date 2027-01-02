# Changelog

Todos los cambios notables en este proyecto serán documentados en este archivo.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [3.1.0] - 2027-01-01

### Added

- **feat(security)**: autenticación JWT obligatoria por defecto (`app.security.enabled=true`) con `JwtAuthenticationFilter` y `JwtDecoder` contra el JWKS de core, validando `issuer` y `audiences`; las rutas públicas se limitan a `/actuator/health`, `/actuator/health/**` y `/error` ([JwtAuthenticationFilter.java], [SecurityConfiguration.java])
- **feat(security)**: autorización por permisos efectivos con `@RequierePermiso` en los controllers de chequera, recibo, MercadoPago y notificación; `PermisoInterceptor` valida el permiso del usuario (o `ROLE_SERVICE` cuando el endpoint lo permite) contra `PermisoEvaluator`, que consulta `/permisoEfectivo/usuario/{userId}` en core con caché de 60 s ([RequierePermiso.java], [PermisoInterceptor.java], [PermisoEvaluator.java], [ChequeraController.java], [ReciboController.java], [MercadoPagoController.java], [CorreoController.java])
- **feat(security)**: propagación de identidad en llamadas Feign con `FeignAuthorizationConfig`: reenvía el `Authorization` del request HTTP actual o, sin contexto de usuario (Kafka/jobs), obtiene un JWT de servicio por `client credentials` con `ServiceTokenClient` y audiencia del servicio destino ([FeignAuthorizationConfig.java], [ServiceTokenClient.java])
- **feat(config)**: `app.mail.*` y `app.logging` pasan a leerse de variables de entorno (`APP_MAIL_*` con defaults vacíos y `APP_LOGGING` con default `info`); Actuator expone `health,info` con probes habilitados y `show-details: never`, y Springdoc/Swagger UI queda deshabilitado por defecto salvo `APP_SWAGGER_ENABLED=true` ([bootstrap.yml])
- **test**: `src/test/resources/application.yml` deshabilita `app.security.enabled` para los tests ([application.yml])

### Changed

- **deps**: se agrega `spring-security-oauth2-jose` para validar JWT ([pom.xml])
- **docs**: el diagrama de arquitectura general incluye la cadena de autenticación/autorización y la propagación de tokens en Feign ([arquitectura-general.mmd])

## [3.0.1] - 2026-12-28

### Changed

- `Dockerfile` pasa a ser runtime-only sobre `eclipse-temurin:25-jre-alpine`: ya no compila con Maven dentro de la imagen, instala `curl` y copia `target/um.tesoreria.sender-service.jar` y los logos institucionales con `--chown=appuser:appgroup`; se agrega `.dockerignore` para reducir el contexto de build ([Dockerfile], [.dockerignore])
- Los workflows `maven.yml`, `deploy-develop.yml` y `deploy-staging.yml` ejecutan `mvn -B -Dsurefire.forkCount=2 verify`, suben el JAR como artefacto (`tesoreria-sender-jar`) y el job `build-image` lo descarga antes de construir la imagen; en `maven.yml` `build-image` ahora depende de `build-and-analyze` ([maven.yml], [deploy-develop.yml], [deploy-staging.yml])
- `maven-surefire-plugin` configura `forkCount` mediante la propiedad `surefire.forkCount` (1 por defecto en local, 2 en CI) con `reuseForks=true` ([pom.xml])

## [3.0.0] - 2026-12-17

### Added

- **feat(recibo)**: `POST /api/tesoreria/sender/recibo/enviar/{facturacionElectronicaId}` responde de forma síncrona un `ResultadoEnvioRecibo` estructurado (`ENVIADO`, `ERROR_TRANSITORIO` o `ERROR_PERMANENTE`, con código y mensaje); clasifica sin dominio como `SIN_DOMICILIO`/`SIN_EMAIL`/`SIN_EMAIL_VALIDO`/`SIN_RECIBO`, dirección inválida como permanente, y errores SMTP/Datos como transitorios. Registra el `recibo_message_check` al enviar y ya no actualiza `facturacion_electronica` en core.

### Removed

- **refactor(recibo)**: se eliminan `GET /recibo/send/{id}` (asíncrono 202), `GET /recibo/sendNext`, `EnviarSiguienteReciboUseCase`, `ObtenerSiguienteFacturacionPendienteUseCase`, `ActualizarFacturacionElectronicaUseCase`, el mapeo de `enviada`/`retries` y el `@Async` del recibo; `CorreoException` agrega `ENVIO` para diferenciar fallos SMTP de errores al armar el mensaje.

### Tests

- `EnviarReciboUseCaseImplTest` y `ReciboIntegracionIT` actualizados para el contrato síncrono, error permanente sin e-mail y verificación de que no se hace `PUT` a core.

## [2.9.3] - 2026-12-14

### Changed
- Actualizado Spring Boot a versión 4.2.0 (desde 4.1.2), Spring Cloud a versión 2026.0.0 (desde 2025.1.4), `springdoc-openapi-starter-webmvc-ui` a versión 3.3.0 (desde 3.1.1), `openpdf` a versión 4.0.0 (desde 3.0.5), `greenmail-junit5` a versión 2.1.17 (desde 2.1.14) y `jacoco-maven-plugin` a versión 0.8.16 (desde 0.8.15) ([pom.xml])
- Migrados `Jsonifier` y los deserializadores Kafka a Jackson 3 (`tools.jackson`), deshabilitando `DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES` para conservar la deserialización de los DTOs; se elimina el bean `ObjectMapper` de `SenderConfiguration` y se usa la autoconfiguración de Spring Boot ([Jsonifier.java], [ChequeraKafkaConfig.java], [NotificacionKafkaConfig.java], [SenderConfiguration.java])
- Tests de serialización actualizados para usar sólo Jackson 3: se quitan las verificaciones con Jackson 2 y se deshabilita `FAIL_ON_NULL_FOR_PRIMITIVES` en los mappers de prueba ([DtoSerializationTest.java], [BorradorImpresionDtoTest.java])

### Removed
- Dependencia `guava` y los overrides de `httpclient`, `commons-lang3` y `commons-fileupload` en `dependencyManagement` ([pom.xml])

## [2.9.2] - 2026-12-10

### Fixed
- El PDF de chequera, reemplazo y cuota resuelve la `LectivoAlternativa` filtrando también por el `alternativaId` de la serie, en lugar de tomar la primera del producto: cuando el alumno tiene más de una alternativa para el mismo producto ya no se imprime el título y las cuotas de otra alternativa ([OpenPdfChequeraGenerator.java])
- Las series legacy con `alternativaId` nulo o `0` se informan como `—` en el PDF (`agregarInfoComun`) y en el HTML del correo (`ChequeraEmailComposer.pie`), en lugar de mostrar `0` como si fuera la alternativa de pago elegida ([OpenPdfChequeraGenerator.java], [ChequeraEmailComposer.java])

## [2.9.1] - 2026-12-02

### Fixed
- El PDF de chequera, reemplazo y cuota ya no se genera vacío cuando el alumno no tiene carrera (preuniversitarios, alumnos sin legajo): `ChequeraDatosAssembler.obtenerCarrera` devuelve `null` en lugar de una `Carrera` vacía y `OpenPdfChequeraGenerator.agregarInfoComun` omite la línea `Carrera` cuando no hay nombre ([ChequeraDatosAssembler.java], [OpenPdfChequeraGenerator.java])
- El nombre del alumno se compone sin `NullPointerException`: `OpenPdfChequeraGenerator.nombreAlumno` tolera persona, apellido, nombre o `personaId` nulos, arma el texto con los datos disponibles e imprime `—` cuando no hay ninguno ([OpenPdfChequeraGenerator.java])
- Las celdas de la ficha del alumno omiten los datos sin valor (`null` o en blanco) en lugar de intentar construir un `Chunk(null)` ([OpenPdfChequeraGenerator.java])
- Tests `laChequeraSeRenderizaSinCarrera` y `laChequeraSeRenderizaConCarrera` en `OpenPdfChequeraGeneratorTest` ([OpenPdfChequeraGeneratorTest.java])

## [2.9.0] - 2026-11-26

### Added
- Ledger de solicitudes de envío en core: nuevo puerto `EnvioSolicitudGateway` con `crear`, `reclamar`, `marcarEnviado`, `marcarFallido` y `marcarOmitida`, y su adaptador Feign `EnvioSolicitudClientAdapter` contra `/api/tesoreria/core/envio/chequera/solicitud`; se suman los modelos `EnvioSolicitudClaim`/`EnvioSolicitudResultado` y los DTOs `EnvioSolicitudDto`, `EnvioSolicitudClaimDto`, `EnvioSolicitudRequestDto`, `EnvioSolicitudFalloDto` y `EnvioSolicitudOmisionDto` ([EnvioSolicitudGateway.java], [EnvioSolicitudClientAdapter.java], [EnvioSolicitudClient.java])
- `EnviarChequeraUseCaseImpl` reclama la solicitud antes de cualquier efecto: si el ledger responde `puedeEnviar=false` no genera PDF ni envía correo y devuelve el motivo; registra las omisiones `SIN_CUOTAS`, `OMITIDA` (documento vacío) y `SIN_CORREOS` (sin destinatarios), informa el fallo ante un error SMTP o una confirmación fallida, y confirma el envío con `marcarEnviado` después del correo exitoso ([EnviarChequeraUseCaseImpl.java])
- `SolicitudEnvioChequera` incorpora `solicitudId` y `chequeraId`, con un constructor legacy de nueve argumentos para el shim REST, y `SendChequeraEvent` agrega `solicitudId`, `chequeraId` y `jobId` ([SolicitudEnvioChequera.java], [SendChequeraEvent.java])
- Consumo Kafka acotado por lote: `spring.kafka.consumer.max-poll-records` (10) y `max-poll-interval-ms` (900000), configurables por `APP_KAFKA_MAX_POLL_RECORDS` y `APP_KAFKA_MAX_POLL_INTERVAL_MS`, y `AckMode.RECORD` en las factories de chequera, cuota y notificación ([bootstrap.yml], [ChequeraKafkaConfig.java], [NotificacionKafkaConfig.java])

### Changed
- Los reintentos del listener de chequera pasan a un backoff fijo de 120 s con 2 reintentos (antes 1 s con 3) para no reenviar correos en bucle; el listener de cuota conserva 1 s con 3 reintentos ([ChequeraKafkaConfig.java])
- `spring.cloud.openfeign.client.config.default.readTimeout` baja de 300000 a 60000 ms para que un llamado lento no agote el `max.poll.interval` del lote ([bootstrap.yml])
- Cuando el evento trae `solicitudId`, el resultado se registra en el ledger y el acuse en `notificacion-resultado` sólo se publica para eventos legacy sin identidad de solicitud; el envío tampoco marca la serie como enviada ni registra `ChequeraMessageCheck`, porque esa transición la resuelve core ([EnviarChequeraUseCaseImpl.java])
- Tests actualizados: `EnviarChequeraUseCaseImplTest` cubre claim denegado, fallo SMTP y confirmación fallida; los stubs de integración agregan los endpoints del ledger y se verifica `sent` en lugar de `marcarEnviada`/`ChequeraMessageCheck` ([EnviarChequeraUseCaseImplTest.java], [StubsCore.java], [ChequeraIntegracionIT.java])
- Diagramas de secuencia de procesamiento de chequera (individual y bulk) actualizados con el reclamo, las omisiones y la confirmación en el ledger ([docs/diagrams/])

## [2.8.1] - 2026-11-25

### Changed
- El envío de chequera y de cuota ya no consulta la inscripción del alumno en el core: `EnviarChequeraUseCaseImpl` y `EnviarCuotaUseCaseImpl` dejan de depender de `PersonaDatosService`, eliminando una llamada Feign por envío ([EnviarChequeraUseCaseImpl.java], [EnviarCuotaUseCaseImpl.java])
- `DestinatariosResolver.resolver(serie, copiaInformes)` resuelve los destinatarios sólo con el domicilio de tesorería de la `ChequeraSerie` (email personal e institucional) y, cuando se pide `copiaInformes`, con el correo de copia del tipo de chequera; los correos del pagador de la facultad ya no se agregan porque provenían del sistema legacy ([DestinatariosResolver.java])
- `PersonaDatosService` deja de exponer `obtenerInscripcionFull` y `PersonaDtoMapper` deja de mapear la inscripción ([PersonaDatosService.java], [PersonaDtoMapper.java])
- Nuevo `DestinatariosResolverTest`: cubre el uso de los correos del domicilio, la copia opcional de informes y el caso sin domicilio ([DestinatariosResolverTest.java])
- Diagrama de secuencia de procesamiento de chequera actualizado: la obtención de datos ya no incluye la inscripción ([docs/diagrams/flujo-procesamiento-chequera.mmd])

### Removed
- Se elimina el modelo y los DTOs de la inscripción, junto con su puerto, caso de uso y endpoint Feign: `ObtenerInscripcionFullUseCase`, `ObtenerInscripcionFullUseCaseImpl`, `InscripcionFull`, `InscripcionFullDto`, `InscripcionDto`, `InscripcionPagoDto`, `PersonaRepository.findInscripcionFull` y `PersonaClient.findInscripcionFull` ([ObtenerInscripcionFullUseCase.java], [InscripcionFull.java], [PersonaClient.java])

## [2.8.0] - 2026-11-21

### Added
- El envío de chequera publica su resultado en el topic `notificacion-resultado` mediante el puerto `ResultadoEnvioChequeraPublisher` y el adaptador Kafka `ResultadoEnvioChequeraKafkaPublisher`, para que core cierre la fila del envío masivo (`frmCheqMail`) con el OK/ERROR de cada chequera ([ResultadoEnvioChequeraPublisher.java], [ResultadoEnvioChequeraKafkaPublisher.java])
- `ResultadoEnvioChequeraEvent` (`eventId`, `occurredAt`, `enviado`, `error`, `referencia { tipo: "CHEQUERA", id: chequeraId }`) se declara dentro del slice `procesos/chequera` con la misma forma JSON que `ResultadoNotificacionEvent`, para no acoplar la chequera al slice de notificación genérica ([ResultadoEnvioChequeraEvent.java])

### Changed
- `EnviarChequeraUseCaseImpl` publica `enviado=false` con el motivo cuando no hay cuotas pendientes o el PDF está vacío, publica `enviado=true` después de marcar la serie como enviada, y publica `enviado=false` con el mensaje de la excepción antes de relanzar un fallo SMTP, de modo que el error handler derive el registro al DLT ([EnviarChequeraUseCaseImpl.java])
- `EnviarChequeraUseCaseImplTest` inyecta el nuevo puerto como mock ([EnviarChequeraUseCaseImplTest.java])
- El topic `notificacion-resultado` ahora también transporta resultados de chequera; su declaración al arrancar no cambia y sigue a cargo de `KafkaTopicsConfiguration` ([KafkaTopicsConfiguration.java])
- Diagramas de secuencia de procesamiento de chequera (individual y bulk) y de arquitectura general actualizados para mostrar la publicación del resultado en `notificacion-resultado` ([docs/diagrams/])

## [2.7.0] - 2026-11-18

### Added
- Endpoint `GET /api/tesoreria/sender/chequera/borrador/{borradorId}`: imprime el borrador de una chequera con la leyenda `BORRADOR — DOCUMENTO SIN VALIDEZ`, marca de agua diagonal y pie `no válido como comprobante de pago`; número `S/N`, sin código de barras, sin código de pago electrónico y sin enlace de MercadoPago. Responde `409 Conflict` cuando el borrador no existe o ya no está `ABIERTO`, y `204 No Content` cuando un borrador abierto no tiene cuotas adeudadas ([ChequeraController.java], [GenerarBorradorPdfUseCaseImpl.java], [OpenPdfChequeraGenerator.java])
- Nuevo slice `datos/borrador`: puerto `BorradorImpresionRepository` y adaptador Feign contra `GET /api/tesoreria/core/emision/chequera/borradores/{borradorId}/impresion` de core, con el snapshot de impresión y su cuota como modelo de dominio ([BorradorChequeraClient.java], [BorradorImpresionClientAdapter.java], [BorradorImpresion.java])
- `DatosBorradorChequera` define el modelo propio del render de borrador y el criterio de cuota adeudada (ni pagada, ni de baja, ni compensada, con `importe1` distinto de cero), por lo que el documento sólo imprime lo que el alumno debe pagar ([DatosBorradorChequera.java])
- `BorradorImpresionDto` deserializa las fechas ISO-8601 del core con o sin fracciones de segundo, sin imponer un patrón que rechace `2026-11-18T12:05:13.692435Z` ([BorradorImpresionDto.java])
- Tests `GenerarBorradorPdfUseCaseImplTest` (borrador abierto, emitido, sin cuotas adeudadas y con al menos una adeudada), `OpenPdfChequeraGeneratorTest` (leyenda `BORRADOR`, `S/N`, ausencia de código de pago y de cuotas pagadas/compensadas/de baja) y `BorradorImpresionDtoTest` (Jackson 2 y Jackson 3) ([src/test/java/um/tesoreria/sender/hexagonal/procesos/chequera/], [BorradorImpresionDtoTest.java])

### Changed
- `crearEstructuraTablaCuota` recibe el título y la cantidad total de cuotas de la alternativa en lugar del `LectivoAlternativa` completo, de modo que el borrador reutilice el mismo layout sin falsificar `ChequeraSerie` ni `ChequeraCuota` ([OpenPdfChequeraGenerator.java])
- El `Dockerfile` copia los PNG de logos institucionales antes de `mvn clean package`: los tests del generador OpenPDF renderizan con ellos y necesitan estar en el directorio de trabajo, igual que en la imagen final ([Dockerfile])
- Rediseño visual del PDF de chequera, reemplazo y cuota: encabezado con logo reducido y línea azul institucional, título y subtítulo (lectivo · arancel · beca) centrados, ficha de datos del alumno en dos columnas con el Código de Pago Electrónico destacado, y cada cuota como una tarjeta con franja azul (cuota y período), importes alineados a la derecha con formato `$ 193.000,00` y enlace subrayado "Click aquí para pagar" de MercadoPago ([OpenPdfChequeraGenerator.java])
- El código de barras se escala al ancho de la tarjeta y se imprime su número debajo ([OpenPdfChequeraGenerator.java])
- La beca sólo se muestra cuando es mayor a 0 ([OpenPdfChequeraGenerator.java])
- Pie de página con la fecha de emisión y el número de página ([OpenPdfChequeraGenerator.java])
- Márgenes simétricos de 36 pt (antes 40/25/40/30) ([OpenPdfChequeraGenerator.java])

## [2.6.1] - 2026-10-29

### Fixed
- `ChequeraEventListener` ya no captura las excepciones del envío: se propagan al `DefaultErrorHandler` de `kafkaListenerContainerFactory`, que reintenta con backoff y, agotados los intentos, deriva a `send-chequera.DLT`. Antes el `catch` commiteaba el offset y el correo se perdía sin reintento ([ChequeraEventListener.java])
- Se declara el DLT faltante `send-cuota.DLT` con las mismas particiones, replication factor y retención de 14 días que los demás DLT; hasta ahora nadie lo declaraba y quedaba sujeto al auto-create del broker en lugar de las particiones y la retención del servicio ([KafkaTopicsConfiguration.java])
- La creación de topics al arrancar vuelve a funcionar: se reemplaza `spring-kafka` por `spring-boot-starter-kafka`, que aporta el módulo `spring-boot-kafka` con `KafkaAutoConfiguration` y el bean `KafkaAdmin` en Spring Boot 4. Sin él los `NewTopic` quedaban inertes ([pom.xml], [KafkaAutoconfiguracionTest.java])

### Changed
- `spring.kafka.admin.fail-fast: true` y `spring.kafka.admin.modify-topic-configs: true`: el servicio no arranca si no puede crear o actualizar sus topics. Los tests desactivan `fail-fast` porque los tests de contexto no levantan broker ([src/main/resources/bootstrap.yml], [src/test/resources/bootstrap.yml])
- `spring.kafka.bootstrap-servers` es sobreescribible por entorno con `SPRING_KAFKA_BOOTSTRAP_SERVERS` ([src/main/resources/bootstrap.yml])
- Los serializadores y deserializadores se pasan como instancias a las factories en lugar de declarar sus clases en las propiedades; se elimina `spring.kafka.consumer.key-deserializer` de la configuración ([KafkaProducerConfig.java], [ChequeraKafkaConfig.java], [NotificacionKafkaConfig.java], [src/main/resources/bootstrap.yml])
- `KafkaChequeraIntegracionIT` verifica el estado del grupo con el enum `GroupState.STABLE` en lugar del string `"Stable"` ([KafkaChequeraIntegracionIT.java])

## [2.6.0] - 2026-10-28

### Added
- `KafkaTopicsConfiguration` declara los topics de los que el servicio es dueño y los crea al arrancar mediante el `KafkaAdmin` auto-configurado: `notificacion-resultado` (lo produce) y los DLT de los listeners que deriva, `send-chequera.DLT` y `send-correo.DLT` ([KafkaTopicsConfiguration.java])
- Los DLT se crean con `app.kafka.topics.partitions` (debe coincidir con las particiones del topic origen, porque el `DeadLetterPublishingRecoverer` publica en la partición del registro original), retención de 14 días (`retention.ms=1209600000`) y `cleanup.policy=delete` ([KafkaTopicsConfiguration.java])
- `min.insync.replicas` se ajusta al replication factor configurado (`min(2, replicas)`), por lo que un clúster de un solo broker sigue siendo arrancable ([KafkaTopicsConfiguration.java])
- Propiedades `app.kafka.topics.partitions` y `app.kafka.topics.replicas`, sobreescribibles por entorno con `APP_KAFKA_TOPIC_PARTITIONS` y `APP_KAFKA_TOPIC_REPLICAS` (por defecto `1`/`1`) ([src/main/resources/bootstrap.yml])
- Test `KafkaTopicsConfigurationTest` que verifica nombre, particiones, replication factor, `min.insync.replicas` y retención de cada topic ([src/test/java/um/tesoreria/sender/configuration/KafkaTopicsConfigurationTest.java])

## [2.5.3] - 2026-10-23

### Fixed
- Consul Discovery resuelve sólo instancias con los health checks en `passing` (`query-passing: true`), evitando que Feign/LoadBalancer enruten hacia instancias fuera de servicio ([src/main/resources/bootstrap.yml])

### Changed
- Actualizado Spring Boot a versión 4.1.2 (desde 4.1.1) ([pom.xml])
- Actualizado Spring Cloud a versión 2025.1.4 (desde 2025.1.3) ([pom.xml])
- Actualizado `archunit-junit5` a versión 1.5.1 (desde 1.4.1) y `jacoco-maven-plugin` a versión 0.8.15 (desde 0.8.13) ([pom.xml])

## [2.5.2] - 2026-10-22

### Fixed
- Los consumidores Kafka aplican explícitamente `ConsumerConfig.AUTO_OFFSET_RESET_CONFIG` al construir sus `ConsumerFactory`, por lo que `spring.kafka.consumer.auto-offset-reset` deja de ignorarse ([ChequeraKafkaConfig.java], [NotificacionKafkaConfig.java])

### Changed
- `spring.kafka.consumer.auto-offset-reset` pasa de `earliest` a `latest` en el perfil de ejecución: si el grupo de consumidores no tiene offsets (nuevo o expirados) ya no se reenvían correos viejos ([src/main/resources/bootstrap.yml])
- Los tests sobrescriben la propiedad a `earliest` para no perder el evento que se publica apenas arranca el contexto, antes de que el listener tenga asignada la partición ([src/test/resources/bootstrap.yml])

## [2.5.1] - 2026-10-22

### Fixed
- `CuotaIntegracionIT` ahora espera dos mensajes en GreenMail (una copia por destinatario: casilla personal e institucional) y verifica un único envío lógico comparando el `Message-ID`, en lugar de asumir un solo mensaje recibido ([src/test/java/um/tesoreria/sender/hexagonal/integration/CuotaIntegracionIT.java])

## [2.5.0] - 2026-10-22

### Added
- Slice `procesos/notificacion`: consumidor del topic `send-correo` (envelope `CorreoEvent` + `CorreoPayload`), caso de uso idempotente por `eventId` y publicación del resultado en `notificacion-resultado`.
- Endpoint genérico `POST /api/tesoreria/sender/correo/enviar` para correos sin adjunto (disparo manual u otros servicios), con validación de destinatarios, asunto y cuerpo.
- Remitente lógico `remitente` (`CHEQUERA` | `RECIBO` | `NOTIFICACION`) y `app.mail.fromnotificacion`; el productor no puede fijar el `From` real.
- Consumidor y endpoint de cuota por ID (topic `send-cuota`) y publicación de `send-chequera` desde el endpoint REST (shim): el envío de chequera se resuelve siempre en el listener.
- `KafkaProducerConfig` del sender (JSON sin `__TypeId__`) y DLT (`send-chequera.DLT`, `send-cuota.DLT`, `send-correo.DLT`) con `DeadLetterPublishingRecoverer`.
- Tests `NotificacionKafkaConfigTest`, `EnviarNotificacionUseCaseImplTest`, `NotificacionIntegracionIT` (envío, idempotencia, resultado y endpoint HTTP) y Kafka embebido compartido por los IT.
- Tests de integración end-to-end (`*IT`) con Failsafe: chequera, recibo, enlace de pago y consumo Kafka ([src/test/java/um/tesoreria/sender/hexagonal/integration])
- Test de contrato del consumidor Kafka: deserializa `send-chequera` sin headers de tipo, con el `__TypeId__` de core y con un type id desconocido ([src/test/java/um/tesoreria/sender/hexagonal/procesos/chequera/infrastructure/kafka/config/ChequeraKafkaConfigTest.java])
- Infraestructura de integración con WireMock (core/MercadoPago), GreenMail (SMTP), `@EmbeddedKafka` y directorio temporal para PDFs/QR ([IntegracionSoporte.java], [StubsCore.java])
- Refactor completo a arquitectura hexagonal con vertical slicing estricto ([src/main/java/um/tesoreria/sender/hexagonal])
- Kernel compartido `hexagonal/shared`: modelos de dominio puros, DTOs de core, mappers y puertos transversales (`SenderSettings`, `DireccionCorreoValidador`) ([src/main/java/um/tesoreria/sender/hexagonal/shared])
- Slices de datos `chequera`, `facturacion`, `persona`, `catalogo`, `preferenciaPago` y `validacionEmail`, cada uno con sus puertos, adaptadores Feign y fachada de aplicación ([src/main/java/um/tesoreria/sender/hexagonal/datos])
- Gateway de correo único (`hexagonal/gateways/correo`) que centraliza `JavaMailSender` para chequeras, recibos y enlaces de pago ([src/main/java/um/tesoreria/sender/hexagonal/gateways/correo])
- Slices de proceso `chequera`, `recibo` y `enlacePago` con casos de uso, puertos de entrada/salida y adaptadores web/Kafka ([src/main/java/um/tesoreria/sender/hexagonal/procesos])
- Tests de casos de uso con Mockito para envío de chequera, envío de recibo y envío de enlace de pago ([src/test/java/um/tesoreria/sender/hexagonal/procesos])
- Reglas de arquitectura con ArchUnit: dominio puro, dependencias hacia adentro y aislamiento entre slices ([src/test/java/um/tesoreria/sender/hexagonal/ArquitecturaHexagonalTest.java])
- Documentación de la nueva estructura y del flujo en `README.md` y `docs/refactor-hexagonal-plan.md`
- Test `DtoSerializationTest` que protege defaults, nombres de propiedades JSON, la propiedad calculada `apellidoNombre`, los builders y el formato de fechas de los DTOs migrados ([src/test/java/um/tesoreria/sender/hexagonal/shared/infrastructure/dto/DtoSerializationTest.java])

### Changed
- Los endpoints `GET /chequera/sendChequera`, `/sendChequera/bulk` y `/sendCuota/{chequeraCuotaId}` responden `202 Accepted` y publican el evento; ya no envían en el hilo HTTP.
- `app.mail.fromnotificacion` con fallback a `fromrecibo`; se elimina `value-deserializer`/`trusted.packages("*")` del `bootstrap.yml` (las factories son explícitas).
- El consumidor de `send-chequera` deserializa por **tipo target** (`useHeadersIfPresent=false`) e ignora `__TypeId__`; el contrato es el JSON del evento, no el FQCN del productor ([ChequeraKafkaConfig.java])
- Tests de integración separados del build rápido con `maven-failsafe-plugin`: `mvn test` corre unitarios y `mvn verify` agrega los `*IT`; el reporte de JaCoCo se genera en `post-integration-test` para incluir la cobertura de integración
- Agregadas dependencias de test `wiremock-standalone`, `greenmail-junit5`, `spring-kafka-test` y `awaitility` ([pom.xml])
- Actualizadas las dependencias `springdoc-openapi-starter-webmvc-ui` 3.0.2 → 3.1.1, `openpdf` 3.0.3 → 3.0.5, `guava` 33.5.0-jre → 33.7.2-jre y `commons-lang3` 3.20.0 → 3.21.0 ([pom.xml])
- Consul publica el estado con `health-check-path: /actuator/health/readiness` y poda la instancia si queda crítica por más de 5 minutos ([bootstrap.yml])
- DTOs de core y de MercadoPago movidos a `hexagonal/shared/infrastructure/dto`; `Jsonifier`/`Jsonifyable` movidos a `hexagonal/shared/infrastructure/support`
- Clientes Feign movidos a los slices de datos y normalizados a `@FeignClient(name = ..., path = ...)`; `@EnableFeignClients` ahora escanea `um.tesoreria.sender.hexagonal`
- Configuración de Kafka movida a `procesos/chequera/infrastructure/kafka/config` conservando topic y group id; el consumidor usa tipo target (sin `trusted.packages("*")`) y el error handler publica en el DLT
- Controladores, servicios y listeners reescritos sobre casos de uso; el topic `send-chequera` conserva su contrato y los endpoints de envío pasan a `202 Accepted`
- `ReciboService.enviarAsync` se mantiene con `@Async` y `CompletableFuture` en la fachada de aplicación del slice `recibo`
- Migrados los 23 DTOs de `um.tesoreria.sender.kotlin.dto.tesoreria.core` (Kotlin) a Java, preservando campos, tipos JVM (primitivo/boxed), valores por defecto, nombres de propiedades JSON, propiedades calculadas y builders ([src/main/java/um/tesoreria/sender/hexagonal/shared/infrastructure/dto/])
- Actualizados los imports de los 26 archivos Java que consumían los DTOs Kotlin
- Eliminado `kotlin-maven-plugin` y rehabilitadas las ejecuciones por defecto de `maven-compiler-plugin` ([pom.xml])

### Removed
- Del consumidor Kafka: `DefaultJacksonJavaTypeMapper` con el mapping `um.tesoreria.core.event.SendChequeraEvent`, `addTrustedPackages("*")` y `setUseTypeMapperForKey(true)`
- Paquetes horizontales `client/`, `controller/`, `consumer/`, `event/`, `service/`, `dto/`, `domain/dto/` y `util/`
- Código sin uso: `PdfDocumentBuilder`, `PdfConstants`, `ChequeraDataProvider`, `PreferenceClient`, `LectivoClient`, `TipoChequeraClient`, `GoogleMailTestRequest`, `generateMatriculaPdf()` y `sendPendientes()`
- Dependencias `kotlin-stdlib` y `jackson-module-kotlin`: el proyecto ya no contiene código ni artefactos Kotlin ([pom.xml])

### Fixed
- `EnviarReciboUseCase` usa el `chequeraPago` ya resuelto en lugar de releerlo del DTO (evitaba un `NullPointerException` cuando la facturación venía sin el anidado)
- Incremento de `retries` null-safe en facturación electrónica
- Los endpoints de PDF de recibo, cuota y chequera de reemplazo devuelven `204 No Content` cuando no hay documento, en lugar de fallar con `FileNotFoundException`
- Corregido el orden de `productoId`/`alternativaId` al buscar la cuota en `generateCuotaPdf` (antes se enviaban invertidos a core)


## [2.4.2] - 2026-10-19

### Changed
- Job `deploy` de `deploy-staging` convertido en matriz con `fail-fast: false` sobre los entornos `staging` y `staging-new`: el runner self-hosted y el `environment` de GitHub se resuelven dinámicamente con `${{ matrix.environment }}`, por lo que cada push a `staging` despliega la misma imagen (por SHA) en ambos entornos ([.github/workflows/deploy-staging.yml])

## [2.4.1] - 2026-08-29

### Added
- Nuevo workflow de CI/CD `deploy-develop`: verificación con Maven (JDK 25), build y publicación de imagen Docker por SHA y despliegue en el runner self-hosted del entorno `develop` ante push a `develop` ([.github/workflows/deploy-develop.yml])
- Nuevo workflow de CI/CD `deploy-staging`: verificación con Maven (JDK 25), build y publicación de imagen Docker por SHA y despliegue en el runner self-hosted del entorno `staging` ante push a `staging` ([.github/workflows/deploy-staging.yml])

### Changed
- Actualizado Spring Boot a versión 4.1.1 (desde 4.1.0) ([pom.xml])
- Actualizado Spring Cloud a versión 2025.1.3 (desde 2025.1.2) ([pom.xml])

## [2.4.0] - 2026-07-27

### Added
- Habilitado `@EnableAsync` en `SenderApplication` para soporte de procesamiento asíncrono con Spring ([src/main/java/um/tesoreria/sender/SenderApplication.java])
- Nuevo método `sendAsync()` en `ReciboService` con `@Async` y `CompletableFuture<String>` para envío asíncrono de recibos ([src/main/java/um/tesoreria/sender/service/ReciboService.java])

### Changed
- Endpoint `GET /send/{facturacionElectronicaId}` cambiado de síncrono a asíncrono: ahora retorna `HTTP 202 Accepted` con mensaje informativo en lugar de `HTTP 200 OK` o `HTTP 400 Bad Request`, delegando el procesamiento real a un hilo asíncrono ([src/main/java/um/tesoreria/sender/controller/ReciboController.java])
- Incrementado `connectTimeout` de OpenFeign de `10000ms` a `15000ms` y `readTimeout` de `60000ms` a `300000ms` para operaciones de larga duración ([src/main/resources/bootstrap.yml])

## [2.3.1] - 2026-07-21

### Fixed
- Agregada validación null-safety en `ChequeraController` para todos los endpoints de generación de PDF: retorna HTTP 204 No Content cuando el filename es null o vacío, evitando `FileNotFoundException` ([src/main/java/um/tesoreria/sender/controller/ChequeraController.java])
- Corregida validación null-safety en `ChequeraService.sendChequera()` y `sendChequeraBulk()`: cambiado `filenameChequera.isEmpty()` a `filenameChequera == null || filenameChequera.isEmpty()` para prevenir `NullPointerException` ([src/main/java/um/tesoreria/sender/service/ChequeraService.java])

### Changed
- Configurado timeout de conexión y lectura para OpenFeign clients: `connectTimeout: 10000ms`, `readTimeout: 60000ms` ([src/main/resources/bootstrap.yml])

## [2.3.0] - 2026-07-19

### Added
- Nuevos endpoints bulk para generación y envío de chequeras: `GET /generatePdf/bulk/{facultadId}/{tipoChequeraId}/{chequeraSerieId}/{alternativaId}/{codigoBarras}`, `GET /generatePdf/completa/bulk/{facultadId}/{tipoChequeraId}/{chequeraSerieId}/{alternativaId}/{codigoBarras}` y `GET /sendChequera/bulk/{facultadId}/{tipoChequeraId}/{chequeraSerieId}/{alternativaId}/{copiaInformes}/{codigoBarras}` ([src/main/java/um/tesoreria/sender/controller/ChequeraController.java])
- Nuevo método `createChequeraContextBulk()` en `ChequeraClient` para obtención de contexto de chequera en lote ([src/main/java/um/tesoreria/sender/client/tesoreria/mercadopago/ChequeraClient.java])
- Nuevo método `generateChequeraPdfBulk()` en `FormulariosToPdfService` para generación de PDF en lote con prefetch de alternativas ([src/main/java/um/tesoreria/sender/service/FormulariosToPdfService.java])
- Nuevo método `sendChequeraBulk()` en `ChequeraService` para envío de chequeras en lote ([src/main/java/um/tesoreria/sender/service/ChequeraService.java])
- Validación local de emails con `localMailValidate()` en `ChequeraService`, reemplazando llamada remota a `toolClient.mailValidate()` ([src/main/java/um/tesoreria/sender/service/ChequeraService.java])

### Changed
- `UMPreferenceMPDto` ahora implementa `Jsonifyable` y usa `@Getter`/`@Setter` en lugar de `@Data` ([src/main/java/um/tesoreria/sender/domain/dto/UMPreferenceMPDto.java])
- Optimizado `FormulariosToPdfService`: pre-fetch de `LectivoAlternativa` list para bulk, evitando llamadas individuales por cuota ([src/main/java/um/tesoreria/sender/service/FormulariosToPdfService.java])
- Refactorizado `addCuotaTable()` y `addCuotaTableReemplazo()` con sobrecarga que acepta lista pre-cargada de alternativas ([src/main/java/um/tesoreria/sender/service/FormulariosToPdfService.java])
- Mejorado logging en `FormulariosToPdfService.generateChequeraPdf()` para iterar preferences individualmente ([src/main/java/um/tesoreria/sender/service/FormulariosToPdfService.java])

## [2.2.1] - 2026-07-10

### Changed
- Refactorizado `jsonify()` en DTOs extrayendo la implementación a una nueva interfaz `Jsonifyable` con método `default`, eliminando duplicación de código en `FacturacionElectronicaDto`, `ChequeraCuotaDto`, `ChequeraFacturacionElectronicaDto`, `ChequeraPagoDto` y `ChequeraSerieDto` ([src/main/java/um/tesoreria/sender/util/Jsonifyable.java])
- Mejorado logging en `ReciboService`: mensajes más descriptivos con formato `\n\n`, cambio de `log.debug` a `log.error` para visibilidad de errores en `makePage` ([src/main/java/um/tesoreria/sender/service/ReciboService.java])
- Reemplazado `replaceAll` por `replace` en `ReciboService.generatePdf()` para reemplazo simple de cadena ([src/main/java/um/tesoreria/sender/service/ReciboService.java])

## [2.2.0] - 2026-06-25

### Added
- Manejo robusto de errores en Kafka consumer con `ErrorHandlingDeserializer` y `DefaultErrorHandler` con retry backoff (2 reintentos con 1s de espera) ([src/main/java/um/tesoreria/sender/configuration/KafkaConsumerConfig.java])
- Type mapping explícito para `SendChequeraEvent` en `JacksonJsonDeserializer`, eliminando la dependencia de serilización genérica (`Object`) ([src/main/java/um/tesoreria/sender/configuration/KafkaConsumerConfig.java])
- Logging de inicialización del Kafka Consumer Factory con bootstrap servers y groupId ([src/main/java/um/tesoreria/sender/configuration/KafkaConsumerConfig.java])

### Changed
- Simplificado `ChequeraEventListener`: reemplazada inyección de `FormulariosToPdfService` + `ObjectMapper` por `ChequeraService`, eliminando la deserialización manual de JSON ([src/main/java/um/tesoreria/sender/consumer/ChequeraEventListener.java])
- Refactorizado `listen()` para recibir `SendChequeraEvent` tipado en lugar de `Object`, con mapeo directo de todos los parámetros incluyendo `copiaInformes` ([src/main/java/um/tesoreria/sender/consumer/ChequeraEventListener.java])

### Fixed
- Corregida deserialización de Kafka para usar `FAIL_ON_UNKNOWN_PROPERTIES` deshabilitado, evitando errores ante cambios en el esquema del evento ([src/main/java/um/tesoreria/sender/configuration/KafkaConsumerConfig.java])

## [2.1.0] - 2026-06-17

### Changed
- Refactorizado `FormulariosToPdfService.fetchData()` para recibir objetos de dominio completos (`FacultadDto`, `TipoChequeraDto`, `LectivoDto`, `ArancelTipoDto`) en lugar de IDs primitivos, eliminando llamadas redundantes a clientes de facultad, tipo chequera y lectivo ([src/main/java/um/tesoreria/sender/service/FormulariosToPdfService.java])
- Refactorizado `addCommonHeaderInfo()` para incluir el nombre del arancel y el porcentaje de beca como parámetros de visualización ([src/main/java/um/tesoreria/sender/service/FormulariosToPdfService.java])
- Simplificado el banner ASCII de la aplicación ([src/main/resources/banner.txt])

### Removed
- Eliminadas dependencias `tipoChequeraClient` y `lectivoClient` de `FormulariosToPdfService` (los datos ahora se obtienen desde `ChequeraSerieDto`) ([src/main/java/um/tesoreria/sender/service/FormulariosToPdfService.java])

## [2.0.1] - 2026-06-15

### Changed
- Actualizado Spring Boot a versión 4.1.0 (desde 4.0.6) ([pom.xml])
- Actualizado Spring Cloud a versión 2025.1.2 (desde 2025.1.0) ([pom.xml])

### Fixed
- Corregido patrón de serialización `@JsonFormat` de `Z` a `XX` en todos los DTOs para conformidad con ISO 8601 en `OffsetDateTime` ([src/main/java/um/tesoreria/sender/domain/dto/MercadoPagoContextDto.java], [src/main/java/um/tesoreria/sender/domain/dto/tesoreria/core/FacturacionElectronicaDto.java], [src/main/java/um/tesoreria/sender/domain/dto/tesoreria/core/InscripcionDto.java], [src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/ChequeraCuotaDto.kt], [src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/ChequeraCuotaReemplazoDto.kt], [src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/ChequeraPagoDto.kt], [src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/ChequeraSerieDto.kt], [src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/ChequeraSerieReemplazoDto.kt], [src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/DomicilioDto.kt], [src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/LectivoDto.kt], [src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/LegajoDto.kt])
- Alineada configuración de test `bootstrap.yml` con nuevo esquema de propiedades mail from ([src/test/resources/bootstrap.yml])

## [2.0.0] - 2026-06-09

### Added
- Nueva propiedad configurable `app.mail.fromrecibo` para definir el remitente en envíos de recibos ([src/main/java/um/tesoreria/sender/service/ReciboService.java], [src/main/resources/bootstrap.yml])
- Validación null-safety con `Objects.requireNonNull()` en MercadoPagoService para evitar NullPointerException ([src/main/java/um/tesoreria/sender/service/MercadoPagoService.java])

### Changed
- Refactorizado MercadoPagoService usando `@RequiredArgsConstructor`, eliminando el constructor explícito ([src/main/java/um/tesoreria/sender/service/MercadoPagoService.java])
- Reemplazado `addresses.toArray(new String[addresses.size()])` por `addresses.toArray(new String[0])` en MercadoPagoService ([src/main/java/um/tesoreria/sender/service/MercadoPagoService.java])
- Actualizado diagrama de secuencia de envío de recibos con participantes detallados (ReciboController, FacturacionElectronicaClient, JavaMailSender, MimeMessageHelper, ReciboMessageCheckClient) y bloques activate/deactivate ([docs/diagrams/flujo-envio-recibo.mmd])

### Fixed
- Alineada configuración de test `src/test/resources/bootstrap.yml` con el nuevo esquema `app.mail.fromchequera` / `app.mail.fromrecibo`, reemplazando la propiedad antigua `app.mail.from` ([src/test/resources/bootstrap.yml])

### Removed
- Eliminada propiedad `app.mail.from` — reemplazada por `app.mail.fromchequera` y `app.mail.fromrecibo` ([src/main/java/um/tesoreria/sender/service/ChequeraService.java], [src/main/resources/bootstrap.yml])

## [1.9.0] - 2026-06-09

### Added
- Nueva propiedad configurable `app.mail.from` para definir el remitente en envíos de chequeras ([src/main/java/um/tesoreria/sender/service/ChequeraService.java], [src/main/resources/bootstrap.yml])
- Configuración externalizada para `spring.mail.host` mediante `${app.mail.host}` ([src/main/resources/bootstrap.yml])

### Changed
- Actualizado Spring Boot a versión 4.0.6 (desde 4.0.5) ([pom.xml])

## [1.8.0] - 2026-04-04

### Changed
- Actualizado Spring Boot a versión 4.0.5 (desde 4.0.2) ([pom.xml])
- Actualizado Kotlin a versión 2.3.20 (desde 2.3.0) ([pom.xml])
- Actualizado Springdoc OpenAPI a versión 3.0.2 (desde 3.0.1) ([pom.xml])
- Actualizado OpenPDF a versión 3.0.3 (desde 3.0.1) ([pom.xml])
- Actualizado GitHub Actions: checkout@v6, setup-java@v5, cache@v5, upload-pages-artifact@v4, deploy-pages@v5, docker/login-action@v4, docker/metadata-action@v6, docker/setup-buildx-action@v4, docker/build-push-action@v7 ([.github/workflows/])
- Actualizado JDK a versión 25 (desde 24) ([.github/workflows/maven.yml], [.github/workflows/generate-docs.yml])

### Added
- Nueva dependencia commons-fileupload 1.6.0 ([pom.xml])

### Fixed
- Eliminado import no utilizado (HttpStatus) en ChequeraController.java ([src/main/java/um/tesoreria/sender/controller/ChequeraController.java])

## [1.7.0] - 2026-03-14

### Added
- feat: Nuevos campos de beca en ChequeraSerieDto (hpum, becaPorcentaje, becaResolucion, becaFecha, becaUserId) ([src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/ChequeraSerieDto.kt])

### Changed
- Actualizado Kafka consumer:迁移 de JsonDeserializer a JacksonJsonDeserializer para mejor rendimiento ([src/main/java/um/tesoreria/sender/configuration/KafkaConsumerConfig.java])
- Migración de FacturacionElectronicaDto de Kotlin a Java para mejor interoperabilidad ([src/main/java/um/tesoreria/sender/domain/dto/tesoreria/core/FacturacionElectronicaDto.java])
- Refactorizado ReciboController usando @RequiredArgsConstructor y ResponseEntityBuilder ([src/main/java/um/tesoreria/sender/controller/ReciboController.java])
- Refactorizado logging en ReciboService usando Jsonifier para mejor legibilidad y rendimiento ([src/main/java/um/tesoreria/sender/service/ReciboService.java])
- Mejorado null safety en ReciboService con Objects.requireNonNull ([src/main/java/um/tesoreria/sender/service/ReciboService.java])
- Añadido método jsonify() a DTOs (ChequeraFacturacionElectronicaDto, ChequeraPagoDto, ReciboMessageCheckDto) para serialización JSON uniforme

## [1.6.0] - 2026-03-13

### Added
- Nuevo DTO GoogleMailTestRequest para testing de emails ([src/main/java/um/tesoreria/sender/domain/dto/GoogleMailTestRequest.java])

### Changed
- Actualizado OpenPDF a versión 3.0.1 (desde 3.0.0) ([pom.xml])
- Simplificado import de Spring Web en ChequeraController usando wildcard ([src/main/java/um/tesoreria/sender/controller/ChequeraController.java])
- Mejorado logging debug en FormulariosToPdfService para depuración de preferences ([src/main/java/um/tesoreria/sender/service/FormulariosToPdfService.java])

## [1.5.0] - 2026-02-04

### Changed
- Actualizado Spring Boot a versión 4.0.2 (desde 3.5.8) ([pom.xml])
- Actualizado Java a versión 25 (desde 24) ([pom.xml], [.github/workflows/maven.yml], [Dockerfile])
- Actualizado Kotlin a versión 2.3.0 (desde 2.2.21) ([pom.xml])
- Actualizado Spring Cloud a versión 2025.1.0 (desde 2025.0.0) ([pom.xml])
- Actualizado Springdoc OpenAPI a versión 3.0.1 (desde 2.8.10) ([pom.xml])
- Actualizado Guava a versión 33.5.0-jre (desde 33.4.8-jre) ([pom.xml])
- Actualizado ZXing Core a versión 3.5.4 (desde 3.5.3) ([pom.xml])
- Actualizado Commons Lang3 a versión 3.20.0 (desde 3.18.0) ([pom.xml])
- Mejorada configuración de Jackson ObjectMapper en SenderConfiguration para registar módulos automáticamente ([src/main/java/um/tesoreria/sender/configuration/SenderConfiguration.java])
- Corregido tipo de datos en ChequeraMessageCheckDto: cambiado de Integer a Int para mejor compatibilidad Kotlin ([src/main/java/um/tesoreria/sender/kotlin/dto/tesoreria/core/ChequeraMessageCheckDto.kt])

## [1.4.0] - 2025-12-14

### Added
- feat: Integration of Spring Kafka for asynchronous Chequera processing.
- feat: New `ChequeraEventListener` and `KafkaConsumerConfig`.

## [1.1.0] - 2025-08-10

### Changed
- Actualizado Spring Boot a versión 3.5.4 (desde 3.5.3) ([pom.xml])
- Añadida configuración de health check para mail en `bootstrap.yml`
- Mejorada seguridad en Dockerfile: permisos explícitos para el usuario de la app

### Fixed
- Correcciones menores de configuración y permisos para despliegue

---

## [1.3.0] - 2025-11-16

### Changed
- Refactorizado el servicio de generación de PDFs (FormulariosToPdfService) para mejorar la modularidad y mantenibilidad.
- Extraída lógica común de generación de PDFs en métodos privados (`createDocument`, `addHeader`, `addCommonHeaderInfo`, `addCuotaTable`, `addCuotaTableReemplazo`, `createCuotaTableStructure`, `createVencimientoParagraph`, `createImporteParagraph`, `addMercadoPagoLink`, `addBarcode`, `fetchData`).
- Mejorado el manejo de errores en la generación de PDFs.
- Añadida verificación de `cuota.getCompensada() == 0` en la lógica de impresión de cuotas.

## [1.2.0] - 2025-11-15

### Added
- Nuevo Jsonifier utility class para serialización JSON simplificada ([src/main/java/um/tesoreria/sender/util/Jsonifier.java])

### Changed
- Actualizado Spring Boot a versión 3.5.6 (desde 3.5.4) ([pom.xml])
- Actualizado Kotlin a versión 2.2.21 (desde 2.2.0) ([pom.xml])
- Actualizado Springdoc OpenAPI a versión 2.8.10 (desde 2.8.9) ([pom.xml])
- Migrado de iText a OpenPDF versión 3.0.0 para mejor compatibilidad y rendimiento ([pom.xml])
- Refactorizados Feign clients con contextId para mejor configuración ([src/main/java/um/tesoreria/sender/client/tesoreria/core/])
- Refactorizados servicios con @RequiredArgsConstructor para inyección de dependencias ([src/main/java/um/tesoreria/sender/service/])
- Mejorada lógica de envío de emails en ChequeraService con métodos separados y validación mejorada ([src/main/java/um/tesoreria/sender/service/ChequeraService.java])
- Actualizado diagrama de flujo de envío de recibos ([docs/diagrams/flujo-envio-recibo.mmd])

### Fixed
- Corregida serialización JSON en logging de servicios ([src/main/java/um/tesoreria/sender/service/])

## [1.0.0] - 2025-07-20

### Added
- Implementación de sistema de deduplicación de mensajes con UUID tracking
- Sistema completo de validación de emails usando ToolClient
- Nuevo `Tool` utility class para conversión de strings a listas
- Nuevo manejo robusto de errores en envío de emails
- Nuevo logo marca_um_65.png para formularios
- Campo emailCopia en TipoChequeraDto
- Endpoint mejorado en PersonaClient para información completa de inscripción
- Nuevos DTOs para manejo de inscripciones:
  - InscripcionFullDto
  - InscripcionDto
  - InscripcionPagoDto
- Sistema de tracking de mensajes con UUID para chequeras y recibos
- Nuevos clientes para seguimiento de mensajes:
  - ChequeraMessageCheckClient
  - ReciboMessageCheckClient
- Modo de reconocimiento manual para consumidores RabbitMQ
- Logging mejorado para procesamiento de mensajes
- Integración completa con ToolClient para validación de emails

### Changed
- Actualizado Spring Boot a versión 3.5.3 (desde 3.4.5)
- Actualizado Java a versión 24 (desde 21)
- Actualizado Kotlin a versión 2.2.0 (desde 2.1.20)
- Actualizado Spring Cloud a versión 2025.0.0 (desde 2024.0.1)
- Actualizado OpenPDF a versión 2.2.4 (desde 2.0.4)
- Actualizado Springdoc OpenAPI a versión 2.8.9 (desde 2.8.8)
- Mejorado el manejo de errores en procesamiento de mensajes
- Optimizado el consumo de memoria y CPU
- Mejorada la lógica de envío de emails para validación previa
- Optimizado el orden de envío de emails en ReciboService
- Actualizada la lógica de impresión en formularios
- Actualizado el manejo de logos institucionales
- Integrada validación completa de emails en ChequeraService

### Fixed
- Error handling en envío de emails con direcciones inválidas
- Manejo de memoria en procesamiento de mensajes
- Validación de emails antes del envío
- Orden de procesamiento de mensajes en RabbitMQ
- Mejorado el proceso de validación de emails con validación previa al envío

### Removed
- Eliminado RabbitMQConfig.java
- Eliminado ChequeraConsumer.java
- Eliminado ReciboConsumer.java
- Eliminado ChequeraMessageDto.kt
- Eliminado ReciboMessageDto.kt
- Eliminada configuración redundante de RabbitMQ
- Removed tester queue and related functionality
- Removed redundant logging statements
- Eliminados archivos no utilizados:
  - ReciboConsumer.java
  - RabbitMQConfig.java
  - TestController.java
  - DeadLetterQueueConsumer.java
  - ChequeraConsumer.java

### Fixed
- Corregido problema de alta utilización de CPU
- Corregido problema de alta utilización de RAM
- Mejorado el manejo de transacciones para evitar pérdida de mensajes
- Optimizado el procesamiento de mensajes para mejor rendimiento
- Fixed potential null pointer issues in message processing
- Fixed email address handling in testing mode
- Corregido el manejo de errores en el envío de emails moviendo el envío antes del bloque catch

### Security
- Added UUID-based message tracking for better security
- Improved error handling to prevent message loss

## [Previous Versions]

[Previous version history will be added here as new versions are released] 