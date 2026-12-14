package com.snap.cade.service;

import com.snap.cade.domain.Configuracion;
import com.snap.cade.domain.MateriaPrima;
import com.snap.cade.domain.PrecioHistorial;
import com.snap.cade.dto.Dtos.MateriaPrimaDTO;
import com.snap.cade.dto.Dtos.MateriaPrimaRequest;
import com.snap.cade.dto.Dtos.PrecioHistDTO;
import com.snap.cade.repo.EquipoComponenteRepository;
import com.snap.cade.repo.MateriaPrimaRepository;
import com.snap.cade.repo.PrecioHistorialRepository;
import com.snap.cade.repo.ProveedorRepository;
import com.snap.cade.security.Permisos;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class MateriaPrimaService {

    private final MateriaPrimaRepository repo;
    private final ProveedorRepository proveedores;
    private final PrecioHistorialRepository historial;
    private final EquipoComponenteRepository componentes;
    private final CostoService costos;
    private final AuditoriaService auditoria;

    public MateriaPrimaService(MateriaPrimaRepository repo, ProveedorRepository proveedores,
                               PrecioHistorialRepository historial, EquipoComponenteRepository componentes,
                               CostoService costos, AuditoriaService auditoria) {
        this.repo = repo;
        this.proveedores = proveedores;
        this.historial = historial;
        this.componentes = componentes;
        this.costos = costos;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<MateriaPrimaDTO> listar() {
        Map<Long, Long> usos = new HashMap<>();
        for (Object[] fila : componentes.contarEquiposPorMateriaPrima())
            usos.put((Long) fila[0], (Long) fila[1]);
        Configuracion cfg = costos.config();
        return repo.findAllByOrderByCodigoAsc().stream()
                .map(mp -> toDto(mp, cfg, usos.getOrDefault(mp.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public MateriaPrimaDTO obtener(Long id) {
        MateriaPrima mp = buscar(id);
        long usos = componentes.contarEquiposPorMateriaPrima().stream()
                .filter(f -> mp.getId().equals(f[0])).map(f -> (Long) f[1]).findFirst().orElse(0L);
        return toDto(mp, costos.config(), usos);
    }

    public List<PrecioHistDTO> historial(Long id) {
        return historial.findByMateriaPrimaIdOrderByFechaDesc(id).stream()
                .map(h -> new PrecioHistDTO(h.getFecha(), h.getPrecioAnterior(), h.getPrecioNuevo(),
                        h.getMoneda(), h.getOrigen(), h.getUsuario()))
                .toList();
    }

    @Transactional
    public MateriaPrimaDTO crear(MateriaPrimaRequest req) {
        String codigo = requerido(req.codigo(), "codigo").toUpperCase();
        if (repo.existsByCodigo(codigo))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una materia prima con el codigo " + codigo);
        MateriaPrima mp = new MateriaPrima();
        mp.setCodigo(codigo);
        aplicar(mp, req);
        repo.save(mp);
        registrarPrecio(mp, null, mp.getPrecio(), "ALTA", null);
        auditoria.registrar("ALTA_MATERIA_PRIMA", "materia_prima", mp.getId(), mp.getCodigo() + " - " + mp.getDescripcion());
        return obtener(mp.getId());
    }

    /** Edicion manual. Si cambia el precio, deja historial y recalcula los equipos que la usan. */
    @Transactional
    public MateriaPrimaDTO actualizar(Long id, MateriaPrimaRequest req) {
        MateriaPrima mp = buscar(id);
        BigDecimal anterior = mp.getPrecio();
        String monedaAnterior = mp.getMoneda();
        aplicar(mp, req);
        repo.save(mp);
        boolean cambioPrecio = anterior.compareTo(mp.getPrecio()) != 0 || !monedaAnterior.equals(mp.getMoneda());
        if (cambioPrecio) {
            registrarPrecio(mp, anterior, mp.getPrecio(), "MANUAL", null);
            auditoria.registrar("CAMBIO_PRECIO", "materia_prima", mp.getId(),
                    mp.getCodigo() + ": " + anterior.stripTrailingZeros().toPlainString() + " -> "
                            + mp.getPrecio().stripTrailingZeros().toPlainString() + " " + mp.getMoneda());
            costos.recalcularPorMateriasPrimas(Set.of(mp.getId()), "Cambio de precio de " + mp.getCodigo());
        } else {
            auditoria.registrar("EDICION_MATERIA_PRIMA", "materia_prima", mp.getId(), mp.getCodigo());
        }
        return obtener(mp.getId());
    }

    void registrarPrecio(MateriaPrima mp, BigDecimal anterior, BigDecimal nuevo, String origen, Long importacionId) {
        PrecioHistorial h = new PrecioHistorial();
        h.setMateriaPrimaId(mp.getId());
        h.setPrecioAnterior(anterior);
        h.setPrecioNuevo(nuevo);
        h.setMoneda(mp.getMoneda());
        h.setOrigen(origen);
        h.setImportacionId(importacionId);
        h.setUsuario(Permisos.usuarioActual());
        h.setFecha(LocalDateTime.now());
        historial.save(h);
    }

    private void aplicar(MateriaPrima mp, MateriaPrimaRequest req) {
        mp.setDescripcion(requerido(req.descripcion(), "descripcion"));
        mp.setRubro(req.rubro());
        mp.setUnidad(requerido(req.unidad(), "unidad"));
        mp.setProveedor(req.proveedorId() == null ? null : proveedores.findById(req.proveedorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Proveedor inexistente")));
        mp.setCodigoProveedor(req.codigoProveedor() == null || req.codigoProveedor().isBlank() ? null : req.codigoProveedor().trim());
        if (req.precio() == null || req.precio().signum() < 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio no puede ser negativo");
        if (mp.getPrecio() == null || mp.getPrecio().compareTo(req.precio()) != 0) mp.setActualizadoEn(LocalDateTime.now());
        mp.setPrecio(req.precio());
        mp.setMoneda("ARS".equalsIgnoreCase(req.moneda()) ? "ARS" : "USD");
        mp.setIvaPct(req.ivaPct() == null ? new BigDecimal("21") : req.ivaPct());
        if (req.activo() != null) mp.setActivo(req.activo());
    }

    private MateriaPrimaDTO toDto(MateriaPrima mp, Configuracion cfg, long usos) {
        BigDecimal variacion = null;
        List<com.snap.cade.domain.PrecioHistorial> h = historial.findByMateriaPrimaIdOrderByFechaDesc(mp.getId());
        if (!h.isEmpty() && h.get(0).getPrecioAnterior() != null && h.get(0).getPrecioAnterior().signum() > 0)
            variacion = h.get(0).getPrecioNuevo().subtract(h.get(0).getPrecioAnterior())
                    .multiply(new BigDecimal("100")).divide(h.get(0).getPrecioAnterior(), 1, RoundingMode.HALF_UP);
        return new MateriaPrimaDTO(mp.getId(), mp.getCodigo(), mp.getDescripcion(), mp.getRubro(), mp.getUnidad(),
                mp.getProveedor() == null ? null : mp.getProveedor().getId(),
                mp.getProveedor() == null ? null : mp.getProveedor().getRazonSocial(),
                mp.getCodigoProveedor(), mp.getPrecio(), mp.getMoneda(),
                costos.precioUsd(mp.getMoneda(), mp.getPrecio(), cfg).setScale(2, RoundingMode.HALF_UP),
                mp.getIvaPct(), mp.getActualizadoEn(), usos, variacion, mp.isActivo());
    }

    MateriaPrima buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la materia prima"));
    }

    static String requerido(String v, String campo) {
        if (v == null || v.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta " + campo);
        return v.trim();
    }
}
