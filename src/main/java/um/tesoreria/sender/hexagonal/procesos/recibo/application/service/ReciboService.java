package um.tesoreria.sender.hexagonal.procesos.recibo.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import um.tesoreria.sender.hexagonal.procesos.recibo.domain.model.ResultadoEnvioRecibo;
import um.tesoreria.sender.hexagonal.procesos.recibo.domain.ports.in.EnviarReciboUseCase;
import um.tesoreria.sender.hexagonal.procesos.recibo.domain.ports.in.GenerarReciboPdfUseCase;
import um.tesoreria.sender.hexagonal.shared.domain.model.DocumentoPdf;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReciboService {

    private final GenerarReciboPdfUseCase generarReciboPdfUseCase;
    private final EnviarReciboUseCase enviarReciboUseCase;

    public DocumentoPdf generarPdf(Long facturacionElectronicaId) {
        return generarReciboPdfUseCase.generar(facturacionElectronicaId);
    }

    public ResultadoEnvioRecibo enviar(Long facturacionElectronicaId) {
        return enviarReciboUseCase.enviar(facturacionElectronicaId);
    }
}
