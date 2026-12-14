package com.snap.cade.service;

import com.snap.cade.domain.Configuracion;
import com.snap.cade.domain.ImportacionLista;
import com.snap.cade.domain.Presupuesto;
import com.snap.cade.dto.Dtos.DashboardDTO;
import com.snap.cade.dto.Dtos.PresupuestoDTO;
import com.snap.cade.repo.ConfiguracionRepository;
import com.snap.cade.repo.ImportacionListaRepository;
import com.snap.cade.repo.MateriaPrimaRepository;
import com.snap.cade.repo.PresupuestoRepository;
import com.snap.cade.security.Permisos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    private final PresupuestoRepository presupuestos;
    private final MateriaPrimaRepository materiasPrimas;
    private final ImportacionListaRepository importaciones;
    private final ConfiguracionRepository configuracion;
    private final PresupuestoService presupuestoService;

    public DashboardService(PresupuestoRepository presupuestos, MateriaPrimaRepository materiasPrimas,
                            ImportacionListaRepository importaciones, ConfiguracionRepository configuracion,
                            PresupuestoService presupuestoService) {
        this.presupuestos = presupuestos;
        this.materiasPrimas = materiasPrimas;
        this.importaciones = importaciones;
        this.configuracion = configuracion;
        this.presupuestoService = presupuestoService;
    }

    @Transactional(readOnly = true)
    public DashboardDTO resumen() {
        LocalDate inicioMes = LocalDate.now().withDayOfMonth(1);
        List<Presupuesto> todos = presupuestos.findAllByOrderByIdDesc();
        long delMes = 0, aceptados = 0;
        BigDecimal monto = BigDecimal.ZERO;
        for (Presupuesto p : todos) {
            if (p.getFecha().isBefore(inicioMes)) continue;
            delMes++;
            monto = monto.add(p.getTotal());
            if ("ACEPTADO".equals(p.getEstado())) aceptados++;
        }
        LocalDateTime limite = LocalDateTime.now().minusDays(90);
        long desactualizadas = materiasPrimas.findAll().stream()
                .filter(m -> m.isActivo() && m.getActualizadoEn() != null && m.getActualizadoEn().isBefore(limite)).count();
        List<PresupuestoDTO> ultimos = todos.stream().limit(5).map(p -> presupuestoService.toDto(p, false)).toList();

        Configuracion cfg = configuracion.findById(1L).orElseThrow();
        List<String> alertas = new ArrayList<>();
        if (Permisos.verCostos()) {
            List<ImportacionLista> imps = importaciones.findTop50ByOrderByFechaDesc();
            if (!imps.isEmpty()) {
                ImportacionLista u = imps.get(0);
                alertas.add("Última lista importada el " + u.getFecha().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
                        + ": " + (u.getSuben() + u.getBajan()) + " precios cambiaron y " + u.getEquiposRecalculados()
                        + " equipos se recalcularon.");
            }
            if (desactualizadas > 0)
                alertas.add(desactualizadas + " materias primas no se actualizan hace más de 90 días.");
        }
        alertas.add("Cotización del dólar: $ " + cfg.getCotizacionDolar().stripTrailingZeros().toPlainString()
                + " (" + cfg.getFuenteCotizacion() + ").");
        return new DashboardDTO(delMes, monto, aceptados, desactualizadas, cfg.getCotizacionDolar(),
                cfg.getFuenteCotizacion(), ultimos, alertas);
    }
}
