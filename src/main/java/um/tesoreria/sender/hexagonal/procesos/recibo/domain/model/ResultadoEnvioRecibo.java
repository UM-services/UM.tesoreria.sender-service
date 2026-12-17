package um.tesoreria.sender.hexagonal.procesos.recibo.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoEnvioRecibo {

    private EstadoResultadoEnvio estado;
    private String codigo;
    private String mensaje;

    public static ResultadoEnvioRecibo enviado() {
        return new ResultadoEnvioRecibo(EstadoResultadoEnvio.ENVIADO, null, "Envío de Correo Ok");
    }

    public static ResultadoEnvioRecibo transitorio(String codigo, String mensaje) {
        return new ResultadoEnvioRecibo(EstadoResultadoEnvio.ERROR_TRANSITORIO, codigo, mensaje);
    }

    public static ResultadoEnvioRecibo permanente(String codigo, String mensaje) {
        return new ResultadoEnvioRecibo(EstadoResultadoEnvio.ERROR_PERMANENTE, codigo, mensaje);
    }
}
