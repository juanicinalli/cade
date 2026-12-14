package com.snap.cade.service;

import com.snap.cade.domain.Configuracion;
import com.snap.cade.repo.ConfiguracionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class ConfiguracionService {

    private final ConfiguracionRepository repo;
    private final AuditoriaService auditoria;
    private final CostoService costos;

    public ConfiguracionService(ConfiguracionRepository repo, AuditoriaService auditoria, CostoService costos) {
        this.repo = repo;
        this.auditoria = auditoria;
        this.costos = costos;
    }

    public Configuracion obtener() {
        return repo.findById(1L).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Falta la configuracion inicial"));
    }

    /** Actualiza la configuracion. Si cambia algo que afecta costos, recalcula todos los equipos. */
    @Transactional
    public Configuracion actualizar(Configuracion nueva) {
        Configuracion c = obtener();
        boolean afectaCostos = distinto(c.getCotizacionDolar(), nueva.getCotizacionDolar())
                || distinto(c.getValorHoraMo(), nueva.getValorHoraMo())
                || distinto(c.getGgDefectoPct(), nueva.getGgDefectoPct());
        String detalle = "Cotizacion " + c.getCotizacionDolar() + " -> " + nueva.getCotizacionDolar()
                + "; valor hora " + c.getValorHoraMo() + " -> " + nueva.getValorHoraMo();
        if (nueva.getCotizacionDolar() == null || nueva.getCotizacionDolar().signum() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cotizacion debe ser mayor a cero");
        c.setCotizacionDolar(nueva.getCotizacionDolar());
        c.setFuenteCotizacion(nueva.getFuenteCotizacion());
        c.setValorHoraMo(nueva.getValorHoraMo());
        c.setGgDefectoPct(nueva.getGgDefectoPct());
        c.setMargenMinimoPct(nueva.getMargenMinimoPct());
        c.setIvaPct(nueva.getIvaPct());
        c.setPuntoVenta(nueva.getPuntoVenta());
        c.setProximoNumero(nueva.getProximoNumero());
        c.setValidezDias(nueva.getValidezDias());
        c.setTerminos(nueva.getTerminos());
        c.setActualizadoEn(LocalDateTime.now());
        repo.save(c);
        auditoria.registrar("CAMBIO_CONFIGURACION", "configuracion", 1L, detalle);
        if (afectaCostos) costos.recalcularTodos("Cambio de configuracion (cotizacion / valor hora / gastos generales)");
        return c;
    }

    private static boolean distinto(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) return a != b;
        return a.compareTo(b) != 0;
    }
}
