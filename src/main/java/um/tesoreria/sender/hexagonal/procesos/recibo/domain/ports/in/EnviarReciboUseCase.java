package um.tesoreria.sender.hexagonal.procesos.recibo.domain.ports.in;

import um.tesoreria.sender.hexagonal.procesos.recibo.domain.model.ResultadoEnvioRecibo;

public interface EnviarReciboUseCase {

    ResultadoEnvioRecibo enviar(Long facturacionElectronicaId);
}
