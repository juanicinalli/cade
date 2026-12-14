package com.snap.cade.web;

import com.snap.cade.domain.Categoria;
import com.snap.cade.domain.Configuracion;
import com.snap.cade.dto.Dtos.DashboardDTO;
import com.snap.cade.repo.CategoriaRepository;
import com.snap.cade.service.AuditoriaService;
import com.snap.cade.service.ConfiguracionService;
import com.snap.cade.service.CostoService;
import com.snap.cade.service.DashboardService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ConfiguracionController {

    private final ConfiguracionService configuracion;
    private final CategoriaRepository categorias;
    private final CostoService costos;
    private final AuditoriaService auditoria;
    private final DashboardService dashboard;

    public ConfiguracionController(ConfiguracionService configuracion, CategoriaRepository categorias,
                                   CostoService costos, AuditoriaService auditoria, DashboardService dashboard) {
        this.configuracion = configuracion;
        this.categorias = categorias;
        this.costos = costos;
        this.auditoria = auditoria;
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public DashboardDTO dashboard() {
        return dashboard.resumen();
    }

    @GetMapping("/configuracion")
    public Configuracion obtener() {
        return configuracion.obtener();
    }

    @PutMapping("/configuracion")
    @PreAuthorize("hasRole('ADMIN')")
    public Configuracion actualizar(@RequestBody Configuracion c) {
        return configuracion.actualizar(c);
    }

    @GetMapping("/categorias")
    public List<Categoria> categorias() {
        return categorias.findAllByOrderByNombreAsc();
    }

    @PostMapping("/categorias")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Categoria crearCategoria(@RequestBody Categoria c) {
        if (c.getNombre() == null || c.getNombre().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta el nombre");
        c.setId(null);
        Categoria g = categorias.save(c);
        auditoria.registrar("ALTA_CATEGORIA", "categoria", g.getId(), g.getNombre());
        return g;
    }

    /** Cambiar gastos generales o margen de una categoria recalcula todos sus equipos. */
    @PutMapping("/categorias/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Categoria actualizarCategoria(@PathVariable Long id, @RequestBody Categoria c) {
        Categoria g = categorias.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String detalle = g.getNombre() + ": GG " + g.getGgPct() + " -> " + c.getGgPct() + ", margen " + g.getMargenPct() + " -> " + c.getMargenPct();
        g.setNombre(c.getNombre());
        g.setGgPct(c.getGgPct());
        g.setMargenPct(c.getMargenPct());
        categorias.save(g);
        auditoria.registrar("CAMBIO_MARGEN_CATEGORIA", "categoria", id, detalle);
        costos.recalcularTodos("Cambio de margenes de " + g.getNombre());
        return g;
    }
}
