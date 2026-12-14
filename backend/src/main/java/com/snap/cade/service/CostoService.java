package com.snap.cade.service;

import com.snap.cade.domain.Configuracion;
import com.snap.cade.domain.CostoHistorial;
import com.snap.cade.domain.Equipo;
import com.snap.cade.domain.EquipoComponente;
import com.snap.cade.domain.MateriaPrima;
import com.snap.cade.repo.ConfiguracionRepository;
import com.snap.cade.repo.CostoHistorialRepository;
import com.snap.cade.repo.EquipoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Calculo del costo de un equipo. Todo en USD:
 * materiales = suma(cantidad x precio de la materia prima, pasado a USD con la cotizacion)
 * directo    = materiales + horas de mano de obra x valor hora + otros costos
 * total      = directo x (1 + gastos generales %)
 * venta      = total x (1 + margen %)
 * Los % del equipo, si estan vacios, salen de su categoria.
 */
@Service
public class CostoService {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final EquipoRepository equipos;
    private final ConfiguracionRepository configuracion;
    private final CostoHistorialRepository historial;

    public CostoService(EquipoRepository equipos, ConfiguracionRepository configuracion,
                        CostoHistorialRepository historial) {
        this.equipos = equipos;
        this.configuracion = configuracion;
        this.historial = historial;
    }

    public record Desglose(BigDecimal materiales, BigDecimal manoObra, BigDecimal otros,
                           BigDecimal ggPct, BigDecimal gg, BigDecimal costoTotal,
                           BigDecimal margenPct, BigDecimal precioVenta) { }

    public Configuracion config() {
        return configuracion.findById(1L).orElseThrow();
    }

    /** Precio unitario en USD de una materia prima (las cargadas en pesos se pasan con la cotizacion). */
    public BigDecimal precioUsd(String moneda, BigDecimal precio, Configuracion cfg) {
        if (precio == null) return BigDecimal.ZERO;
        if ("ARS".equalsIgnoreCase(moneda))
            return precio.divide(cfg.getCotizacionDolar(), 4, RoundingMode.HALF_UP);
        return precio;
    }

    public BigDecimal ggPct(Equipo e) {
        return e.getGgPct() != null ? e.getGgPct() : e.getCategoria().getGgPct();
    }

    public BigDecimal margenPct(Equipo e) {
        return e.getMargenPct() != null ? e.getMargenPct() : e.getCategoria().getMargenPct();
    }

    /**
     * Calcula sin guardar. preciosUsdNuevos permite simular precios (id de materia prima -> precio USD),
     * por ejemplo para mostrar el impacto de una lista de proveedor antes de confirmarla.
     */
    public Desglose calcular(Equipo e, Configuracion cfg, Map<Long, BigDecimal> preciosUsdNuevos) {
        BigDecimal materiales = BigDecimal.ZERO;
        for (EquipoComponente c : e.getComponentes()) {
            MateriaPrima mp = c.getMateriaPrima();
            BigDecimal precio = (preciosUsdNuevos != null && preciosUsdNuevos.containsKey(mp.getId()))
                    ? preciosUsdNuevos.get(mp.getId())
                    : precioUsd(mp.getMoneda(), mp.getPrecio(), cfg);
            materiales = materiales.add(precio.multiply(c.getCantidad()));
        }
        BigDecimal manoObra = nz(e.getHorasMo()).multiply(nz(cfg.getValorHoraMo()));
        BigDecimal otros = nz(e.getOtrosCostos());
        BigDecimal directo = materiales.add(manoObra).add(otros);
        BigDecimal ggPct = ggPct(e);
        BigDecimal gg = directo.multiply(ggPct).divide(CIEN, 4, RoundingMode.HALF_UP);
        BigDecimal total = directo.add(gg);
        BigDecimal margenPct = margenPct(e);
        BigDecimal venta = total.multiply(BigDecimal.ONE.add(margenPct.divide(CIEN, 6, RoundingMode.HALF_UP)));
        return new Desglose(r(materiales), r(manoObra), r(otros), ggPct, r(gg), r(total), margenPct, r(venta));
    }

    /** Recalcula y guarda un equipo; deja historial si el costo cambio. */
    @Transactional
    public boolean recalcular(Equipo e, Configuracion cfg, String motivo) {
        Desglose d = calcular(e, cfg, null);
        BigDecimal anterior = e.getCostoTotal();
        boolean cambio = anterior == null || anterior.compareTo(d.costoTotal()) != 0;
        e.setCostoMateriales(d.materiales());
        e.setCostoTotal(d.costoTotal());
        e.setPrecioVenta(d.precioVenta());
        e.setRecalculadoEn(LocalDateTime.now());
        equipos.save(e);
        if (cambio) {
            CostoHistorial h = new CostoHistorial();
            h.setEquipoId(e.getId());
            h.setCostoAnterior(anterior);
            h.setCostoNuevo(d.costoTotal());
            h.setMotivo(motivo);
            historial.save(h);
        }
        return cambio;
    }

    /** Recalcula en cascada todos los equipos que usan esas materias primas. Devuelve cuantos cambiaron. */
    @Transactional
    public int recalcularPorMateriasPrimas(Collection<Long> mpIds, String motivo) {
        if (mpIds == null || mpIds.isEmpty()) return 0;
        Configuracion cfg = config();
        int n = 0;
        for (Equipo e : equipos.findUsandoMateriasPrimas(mpIds))
            if (recalcular(e, cfg, motivo)) n++;
        return n;
    }

    @Transactional
    public int recalcularTodos(String motivo) {
        Configuracion cfg = config();
        List<Equipo> todos = equipos.findAll();
        int n = 0;
        for (Equipo e : todos)
            if (recalcular(e, cfg, motivo)) n++;
        return n;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static BigDecimal r(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
