package com.snap.cade.web;

import com.snap.cade.domain.Proveedor;
import com.snap.cade.repo.ProveedorRepository;
import com.snap.cade.service.AuditoriaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
@PreAuthorize("hasAnyRole('ADMIN','COSTOS')")
public class ProveedorController {

    private final ProveedorRepository repo;
    private final AuditoriaService auditoria;

    public ProveedorController(ProveedorRepository repo, AuditoriaService auditoria) {
        this.repo = repo;
        this.auditoria = auditoria;
    }

    @GetMapping
    public List<Proveedor> listar() {
        return repo.findAllByOrderByRazonSocialAsc();
    }

    @GetMapping("/{id}")
    public Proveedor obtener(@PathVariable Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el proveedor"));
    }

    @PostMapping
    @Transactional
    public Proveedor crear(@RequestBody Proveedor p) {
        validar(p);
        p.setId(null);
        Proveedor g = repo.save(p);
        auditoria.registrar("ALTA_PROVEEDOR", "proveedor", g.getId(), g.getRazonSocial());
        return g;
    }

    @PutMapping("/{id}")
    @Transactional
    public Proveedor actualizar(@PathVariable Long id, @RequestBody Proveedor p) {
        obtener(id);
        validar(p);
        p.setId(id);
        Proveedor g = repo.save(p);
        auditoria.registrar("EDICION_PROVEEDOR", "proveedor", id, g.getRazonSocial());
        return g;
    }

    private static void validar(Proveedor p) {
        if (p.getRazonSocial() == null || p.getRazonSocial().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta la razon social");
        if (p.getColCodigo() == null || !p.getColCodigo().trim().matches("[A-Za-z]{1,3}")
                || p.getColPrecio() == null || !p.getColPrecio().trim().matches("[A-Za-z]{1,3}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las columnas de codigo y precio deben ser letras (A, B, C...)");
        p.setColCodigo(p.getColCodigo().trim().toUpperCase());
        p.setColPrecio(p.getColPrecio().trim().toUpperCase());
        if (p.getColDescripcion() != null) p.setColDescripcion(p.getColDescripcion().trim().toUpperCase());
        if (p.getFilaInicio() == null || p.getFilaInicio() < 1) p.setFilaInicio(2);
        if (p.getMonedaLista() == null) p.setMonedaLista("USD");
    }
}
