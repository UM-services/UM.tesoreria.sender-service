package um.tesoreria.sender.hexagonal.integration;

import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.mail.Multipart;
import java.nio.file.Files;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.http.ResponseEntity;

class ReciboIntegracionIT extends IntegracionSoporte {

    @Test
    void generaPdfOriginalYDuplicadoConQr() throws Exception {
        StubsCore.reciboCompleto(true, true);

        var respuesta = getBytes("/api/tesoreria/sender/recibo/pdf/5");

        assertEquals(200, respuesta.getStatusCode().value());
        var archivo = reporte("5.pdf");
        assertTrue(Files.exists(archivo));
        assertTrue(Files.exists(reporte("12345678901234.png")), "debe generar el QR AFIP");

        try (var reader = new PdfReader(archivo.toString())) {
            assertEquals(2, reader.getNumberOfPages());
            String original = new PdfTextExtractor(reader).getTextFromPage(1);
            String duplicado = new PdfTextExtractor(reader).getTextFromPage(2);
            assertTrue(original.contains("ORIGINAL"));
            assertTrue(duplicado.contains("DUPLICADO"));
            assertTrue(original.contains("CAE Nro"));
            assertTrue(original.contains("20111111112"));
        }
    }

    @Test
    void enviaElReciboConResultadoEstructuradoYSinActualizarElCore() throws Exception {
        StubsCore.reciboCompleto(true, true);

        var respuesta = post("/api/tesoreria/sender/recibo/enviar/5");

        assertEquals(200, respuesta.getStatusCode().value());
        assertTrue(respuesta.getBody().contains("\"estado\":\"ENVIADO\""), respuesta.getBody());
        await().atMost(Duration.ofSeconds(20)).until(() -> CORREO.getReceivedMessages().length > 0);
        var mensaje = CORREO.getReceivedMessages()[0];
        assertTrue(mensaje.getSubject().startsWith("Envío Automático de Recibo ->"));
        assertTrue(mensaje.getContent() instanceof Multipart);

        await().atMost(Duration.ofSeconds(20)).until(
                () -> !CORE.findAll(postRequestedFor(urlEqualTo(StubsCore.RECIBO_CHECK))).isEmpty());
        CORE.verify(0, putRequestedFor(urlEqualTo(StubsCore.FACTURACION)));
    }

    @Test
    void sinEmailsDevuelveErrorPermanenteSinEnviar() {
        StubsCore.reciboCompleto(true, false);

        var respuesta = post("/api/tesoreria/sender/recibo/enviar/5");

        assertEquals(200, respuesta.getStatusCode().value());
        assertTrue(respuesta.getBody().contains("\"estado\":\"ERROR_PERMANENTE\""), respuesta.getBody());
        assertTrue(respuesta.getBody().contains("\"codigo\":\"SIN_EMAIL\""), respuesta.getBody());
        assertEquals(0, CORREO.getReceivedMessages().length);
        CORE.verify(0, putRequestedFor(urlEqualTo(StubsCore.FACTURACION)));
    }

    private ResponseEntity<String> post(String path) {
        return http().post().uri(path).retrieve().toEntity(String.class);
    }
}
