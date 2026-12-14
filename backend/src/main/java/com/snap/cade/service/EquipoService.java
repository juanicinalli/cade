package com.snap.cade.service;

import com.snap.cade.domain.Configuracion;
import com.snap.cade.domain.Equipo;
import com.snap.cade.domain.EquipoComponente;
import com.snap.cade.domain.MateriaPrima;
import com.snap.cade.dto.Dtos.ComponenteDTO;
import com.snap.cade.dto.Dtos.ComponenteRequest;
import com.snap.cade.dto.Dtos.CostoHistDTO;
import com.snap.cade.dto.Dtos.EquipoDTO;
import com.snap.cade.dto.Dtos.EquipoRequest;
import com.snap.cade.repo.CategoriaRepository;
import com.snap.cade.repo.CostoHistorialRepository;
import com.snap.cade.repo.EquipoRepository;
import com.snap.cade.repo.MateriaPrimaRepository;
import com.snap.cade.security.Permisos;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class EquipoService {

    private final EquipoRepository repo;
    private final CategoriaRepository categorias;
    private final MateriaPrimaRepository materiasPrimas;
    private final CostoHistorialRepository historial;
    private final CostoService costos;
    private final AuditoriaService auditoria;

    public EquipoService(EquipoRepository repo, CategoriaRepository categorias, MateriaPrimaRepository materiasPrimas,
                         CostoHistorialRepository historial, CostoService costos, AuditoriaService auditoria) {
        this.repo = repo;
        this.categorias = categorias;
        this.materiasPrimas = materiasPrimas;
        this.historial = historial;
        this.costos = costos;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<EquipoDTO> listar() {
        Configuracion cfg = costos.config();
        return repo.findAllByOrderByNombreAsc().stream().map(e -> toDto(e, cfg, false)).toList();
    }

    @Transactional(readOnly = true)
    public EquipoDTO obtener(Long id) {
        return toDto(buscar(id), costos.config(), true);
    }

    @Transactional(readOnly = true)
    public List<CostoHistDTO> historial(Long id) {
        if (!Permisos.verCostos()) return List.of();
        return historial.findTop24ByEquipoIdOrderByFechaDesc(id).stream()
                .map(h -> new CostoHistDTO(h.getFecha(), h.getCostoAnterior(), h.getCostoNuevo(), h.getMotivo()))
                .toList();
    }

    @Transactional
    public EquipoDTO crear(EquipoRequest req) {
        String codigo = MateriaPrimaService.requerido(req.codigo(), "codigo").toUpperCase();
        if (repo.existsByCodigo(codigo))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un equipo con el codigo " + codigo);
        Equipo e = new Equipo();
        e.setCodigo(codigo);
        aplicar(e, req);
        repo.save(e);
        costos.recalcular(e, costos.config(), "Alta del equipo");
        auditoria.registrar("ALTA_EQUIPO", "equipo", e.getId(), e.getCodigo() + " - " + e.getNombre());
        return obtener(e.getId());
    }

    @Transactional
    public EquipoDTO actualizar(Long id, EquipoRequest req) {
        Equipo e = buscar(id);
        BigDecimal antes = e.getCostoTotal();
        aplicar(e, req);
        repo.save(e);
        costos.recalcular(e, costos.config(), "Edicion del detalle");
        auditoria.registrar("EDICION_EQUIPO", "equipo", e.getId(),
                e.getCodigo() + ": costo " + antes + " -> " + e.getCostoTotal());
        return obtener(e.getId());
    }

    /** Copia un equipo con su detalle, para crear una variante. */
    @Transactional
    public EquipoDTO duplicar(Long id) {
        Equipo o = buscar(id);
        Equipo c = new Equipo();
        String codigo = o.getCodigo() + "-COPIA";
        int i = 2;
        while (repo.existsByCodigo(codigo)) codigo = o.getCodigo() + "-COPIA" + (i++);
        c.setCodigo(codigo);
        c.setNombre(o.getNombre() + " (copia)");
        c.setCategoria(o.getCategoria());
        c.setDescripcion(o.getDescripcion());
        c.setHorasMo(o.getHorasMo());
        c.setOtrosCostos(o.getOtrosCostos());
        c.setGgPct(o.getGgPct());
        c.setMargenPct(o.getMargenPct());
        c.setFoto(o.getFoto());
        c.setFotoTipo(o.getFotoTipo());
        for (EquipoComponente oc : o.getComponentes()) {
            EquipoComponente nc = new EquipoComponente();
            nc.setEquipo(c);
            nc.setMateriaPrima(oc.getMateriaPrima());
            nc.setCantidad(oc.getCantidad());
            c.getComponentes().add(nc);
        }
        repo.save(c);
        costos.recalcular(c, costos.config(), "Duplicado de " + o.getCodigo());
        auditoria.registrar("DUPLICADO_EQUIPO", "equipo", c.getId(), o.getCodigo() + " -> " + c.getCodigo());
        return obtener(c.getId());
    }

    @Transactional
    public void guardarFoto(Long id, byte[] datos, String tipo) {
        if (tipo == null || !tipo.startsWith("image/"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La foto debe ser una imagen (JPG o PNG)");
        Equipo e = buscar(id);
        e.setFoto(datos);
        e.setFotoTipo(tipo);
        repo.save(e);
        auditoria.registrar("FOTO_EQUIPO", "equipo", id, e.getCodigo());
    }

    @Transactional(readOnly = true)
    public Equipo buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el equipo"));
    }

    private void aplicar(Equipo e, EquipoRequest req) {
        e.setNombre(MateriaPrimaService.requerido(req.nombre(), "nombre"));
        if (req.categoriaId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta la categoria");
        e.setCategoria(categorias.findById(req.categoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categoria inexistente")));
        e.setDescripcion(req.descripcion());
        e.setHorasMo(req.horasMo() == null ? BigDecimal.ZERO : req.horasMo());
        e.setOtrosCostos(req.otrosCostos() == null ? BigDecimal.ZERO : req.otrosCostos());
        e.setGgPct(req.ggPct());
        e.setMargenPct(req.margenPct());
        if (req.activo() != null) e.setActivo(req.activo());
        if (req.componentes() != null) {
            e.getComponentes().clear();
            for (ComponenteRequest cr : req.componentes()) {
                if (cr.materiaPrimaId() == null || cr.cantidad() == null || cr.cantidad().signum() <= 0) continue;
                MateriaPrima mp = materiasPrimas.findById(cr.materiaPrimaId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Materia prima inexistente"));
                EquipoComponente c = new EquipoComponente();
                c.setEquipo(e);
                c.setMateriaPrima(mp);
                c.setCantidad(cr.cantidad());
                e.getComponentes().add(c);
            }
        }
    }

    /** Arma el DTO. Sin permiso de costos, solo viaja el precio de venta. */
    EquipoDTO toDto(Equipo e, Configuracion cfg, boolean conDetalle) {
        boolean ver = Permisos.verCostos();
        List<ComponenteDTO> comps = new ArrayList<>();
        BigDecimal mo = null, gg = null;
        if (ver) {
            CostoService.Desglose d = costos.calcular(e, cfg, null);
            mo = d.manoObra();
            gg = d.gg();
            if (conDetalle) {
                for (EquipoComponente c : e.getComponentes()) {
                    MateriaPrima mp = c.getMateriaPrima();
                    BigDecimal pu = costos.precioUsd(mp.getMoneda(), mp.getPrecio(), cfg);
                    comps.add(new ComponenteDTO(c.getId(), mp.getId(), mp.getCodigo(), mp.getDescripcion(), mp.getUnidad(),
                            mp.getProveedor() == null ? null : mp.getProveedor().getRazonSocial(), c.getCantidad(),
                            pu.setScale(2, RoundingMode.HALF_UP),
                            pu.multiply(c.getCantidad()).setScale(2, RoundingMode.HALF_UP), mp.getActualizadoEn()));
                }
            }
        }
        return new EquipoDTO(e.getId(), e.getCodigo(), e.getNombre(), e.getCategoria().getId(), e.getCategoria().getNombre(),
                e.getDescripcion(), ver ? e.getHorasMo() : null, ver ? e.getOtrosCostos() : null,
                ver ? e.getGgPct() : null, ver ? e.getMargenPct() : null, e.getFoto() != null,
                ver ? e.getCostoMateriales() : null, mo, gg, ver ? costos.ggPct(e) : null,
                ver ? e.getCostoTotal() : null, ver ? costos.margenPct(e) : null,
                e.getPrecioVenta(), e.getRecalculadoEn(), e.isActivo(), comps);
    }
}
