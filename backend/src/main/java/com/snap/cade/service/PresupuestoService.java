package com.snap.cade.service;

import com.snap.cade.domain.Cliente;
import com.snap.cade.domain.Configuracion;
import com.snap.cade.domain.Equipo;
import com.snap.cade.domain.Presupuesto;
import com.snap.cade.domain.PresupuestoItem;
import com.snap.cade.dto.Dtos.ItemRequest;
import com.snap.cade.dto.Dtos.PresupuestoDTO;
import com.snap.cade.dto.Dtos.PresupuestoItemDTO;
import com.snap.cade.dto.Dtos.PresupuestoRequest;
import com.snap.cade.repo.ClienteRepository;
import com.snap.cade.repo.ConfiguracionRepository;
import com.snap.cade.repo.EquipoRepository;
import com.snap.cade.repo.PresupuestoRepository;
import com.snap.cade.security.Permisos;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class PresupuestoService {

    public static final Set<String> ESTADOS = Set.of("BORRADOR", "ENVIADO", "ACEPTADO", "RECHAZADO");
    private static final BigDecimal CIEN = new BigDecimal("100");

    private final PresupuestoRepository repo;
    private final ClienteRepository clientes;
    private final EquipoRepository equipos;
    private final ConfiguracionRepository configuracion;
    private final AuditoriaService auditoria;

    public PresupuestoService(PresupuestoRepository repo, ClienteRepository clientes, EquipoRepository equipos,
                              ConfiguracionRepository configuracion, AuditoriaService auditoria) {
        this.repo = repo;
        this.clientes = clientes;
        this.equipos = equipos;
        this.configuracion = configuracion;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<PresupuestoDTO> listar() {
        return repo.findAllByOrderByIdDesc().stream().map(p -> toDto(p, false)).toList();
    }

    @Transactional(readOnly = true)
    public PresupuestoDTO obtener(Long id) {
        return toDto(buscar(id), true);
    }

    /** Crea el presupuesto con los precios de venta vigentes (quedan fijos en el presupuesto). */
    @Transactional
    public PresupuestoDTO crear(PresupuestoRequest req) {
        if (req.clienteId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elegi el cliente");
        if (req.items() == null || req.items().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agrega al menos un equipo");
        Cliente cliente = clientes.findById(req.clienteId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cliente inexistente"));
        Configuracion cfg = configuracion.findById(1L).orElseThrow();

        Presupuesto p = new Presupuesto();
        p.setNumero(cfg.getPuntoVenta() + "-" + String.format("%05d", cfg.getProximoNumero()));
        cfg.setProximoNumero(cfg.getProximoNumero() + 1);
        configuracion.save(cfg);
        p.setCliente(cliente);
        p.setFecha(LocalDate.now());
        p.setEstado("BORRADOR");
        p.setMoneda("ARS".equalsIgnoreCase(req.moneda()) ? "ARS" : "USD");
        p.setCotizacion(cfg.getCotizacionDolar());
        p.setDescuentoPct(req.descuentoPct() == null ? BigDecimal.ZERO : req.descuentoPct());
        p.setIvaPct(cfg.getIvaPct());
        p.setValidezDias(req.validezDias() == null ? cfg.getValidezDias() : req.validezDias());
        p.setPlazoEntrega(req.plazoEntrega());
        p.setCondicionPago(req.condicionPago());
        p.setObservaciones(req.observaciones());
        p.setUsuario(Permisos.usuarioActual());
        p.setCreatedAt(LocalDateTime.now());

        int orden = 0;
        BigDecimal subtotal = BigDecimal.ZERO;
        for (ItemRequest ir : req.items()) {
            if (ir.equipoId() == null || ir.cantidad() == null || ir.cantidad().signum() <= 0) continue;
            Equipo e = equipos.findById(ir.equipoId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Equipo inexistente"));
            PresupuestoItem it = new PresupuestoItem();
            it.setPresupuesto(p);
            it.setEquipoId(e.getId());
            it.setCodigo(e.getCodigo());
            it.setDescripcion(e.getNombre());
            it.setCantidad(ir.cantidad());
            it.setPrecioUnit(e.getPrecioVenta());
            it.setSubtotal(e.getPrecioVenta().multiply(ir.cantidad()).setScale(2, RoundingMode.HALF_UP));
            it.setOrden(orden++);
            p.getItems().add(it);
            subtotal = subtotal.add(it.getSubtotal());
        }
        if (p.getItems().isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agrega al menos un equipo");
        BigDecimal descuento = subtotal.multiply(p.getDescuentoPct()).divide(CIEN, 2, RoundingMode.HALF_UP);
        BigDecimal neto = subtotal.subtract(descuento);
        BigDecimal iva = neto.multiply(p.getIvaPct()).divide(CIEN, 2, RoundingMode.HALF_UP);
        p.setSubtotal(subtotal);
        p.setDescuento(descuento);
        p.setIva(iva);
        p.setTotal(neto.add(iva));
        repo.save(p);
        auditoria.registrar("ALTA_PRESUPUESTO", "presupuesto", p.getId(),
                p.getNumero() + " - " + cliente.getRazonSocial() + " - USD " + p.getTotal());
        return toDto(p, true);
    }

    @Transactional
    public PresupuestoDTO cambiarEstado(Long id, String estado) {
        String e = estado == null ? "" : estado.trim().toUpperCase();
        if (!ESTADOS.contains(e)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado invalido");
        Presupuesto p = buscar(id);
        String antes = p.getEstado();
        p.setEstado(e);
        repo.save(p);
        auditoria.registrar("CAMBIO_ESTADO_PRESUPUESTO", "presupuesto", id, p.getNumero() + ": " + antes + " -> " + e);
        return toDto(p, true);
    }

    @Transactional(readOnly = true)
    public Presupuesto buscar(Long id) {
        Presupuesto p = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el presupuesto"));
        p.getItems().size(); // inicializa la coleccion para el PDF
        return p;
    }

    PresupuestoDTO toDto(Presupuesto p, boolean conItems) {
        List<PresupuestoItemDTO> items = !conItems ? List.of() : p.getItems().stream()
                .map(i -> new PresupuestoItemDTO(i.getId(), i.getEquipoId(), i.getCodigo(), i.getDescripcion(),
                        i.getCantidad(), i.getPrecioUnit(), i.getSubtotal(),
                        i.getEquipoId() != null && equipos.findById(i.getEquipoId()).map(e -> e.getFoto() != null).orElse(false)))
                .toList();
        return new PresupuestoDTO(p.getId(), p.getNumero(), p.getCliente().getId(), p.getCliente().getRazonSocial(),
                p.getFecha(), p.getEstado(), p.getMoneda(), p.getCotizacion(), p.getDescuentoPct(), p.getIvaPct(),
                p.getValidezDias(), p.getPlazoEntrega(), p.getCondicionPago(), p.getObservaciones(),
                p.getSubtotal(), p.getDescuento(), p.getIva(), p.getTotal(), p.getUsuario(),
                p.getItems().size(), items);
    }
}
