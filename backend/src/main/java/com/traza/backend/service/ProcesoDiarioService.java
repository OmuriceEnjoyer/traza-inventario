package com.traza.backend.service;

import com.traza.backend.entity.Empresa;
import com.traza.backend.repository.EmpresaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;

/**
 * El proceso que mantiene las alertas al día (D18).
 *
 * <p>Corre en tres momentos, no en uno:
 * <ol>
 *   <li><strong>00:05 de America/Lima</strong>, para que al abrir la app por la
 *       mañana las etiquetas ya digan "Vence hoy" y no "Vence mañana";</li>
 *   <li><strong>al arrancar la aplicación</strong>, porque la instancia de
 *       Railway puede estar dormida o reiniciarse justo a esa hora;</li>
 *   <li>al registrar un movimiento, vía {@link com.traza.backend.event.StockAlertListener}.</li>
 * </ol>
 *
 * <p>La hora que configura el restaurante (7:30) es la del <strong>resumen
 * diario</strong>, no la de generación: cuando llega el resumen, las alertas ya
 * están al día. Son dos cosas distintas y conviene no mezclarlas.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProcesoDiarioService {

    private final EmpresaRepository empresaRepository;
    private final ProcesoEmpresaService procesoEmpresaService;
    private final LoteService loteService;
    private final Clock clock;

    /** El disparo de las 00:05. */
    @Scheduled(cron = "0 5 0 * * *", zone = "America/Lima")
    public void ejecutarProgramado() {
        ejecutar();
    }

    /**
     * El disparo al arrancar. Es {@code void} a propósito: un
     * {@code @EventListener} que devuelve algo publica ese algo como un evento
     * nuevo, y no es lo que queremos.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void ejecutarAlArrancar() {
        ejecutar();
    }

    public Resumen ejecutar() {
        LocalDate hoy = LocalDate.now(clock);

        int lotesCerrados = loteService.cerrarVencidos(hoy);

        int empresasOk = 0;
        int empresasConError = 0;
        int alertasCreadas = 0;

        for (Empresa empresa : empresaRepository.findAll()) {
            try {
                alertasCreadas += procesoEmpresaService.procesar(empresa.getId(), hoy);
                empresasOk++;
            } catch (RuntimeException e) {
                // Un restaurante con un dato raro no puede dejar a los demás sin
                // alertas por la mañana: se anota y se sigue con el siguiente.
                empresasConError++;
                log.error("Falló el proceso diario de la empresa id={}: {}",
                        empresa.getId(), e.getMessage(), e);
            }
        }

        Resumen resumen = new Resumen(hoy, lotesCerrados, alertasCreadas, empresasOk, empresasConError);
        log.info("Proceso diario {}: {} lote(s) cerrado(s), {} alerta(s) creada(s), "
                        + "{} empresa(s) procesada(s), {} con error",
                hoy, lotesCerrados, alertasCreadas, empresasOk, empresasConError);
        return resumen;
    }

    public record Resumen(LocalDate fecha,
                          int lotesCerrados,
                          int alertasCreadas,
                          int empresasProcesadas,
                          int empresasConError) {
    }
}
