package com.snap.cade.web;

import com.snap.cade.dto.Dtos.MateriaPrimaDTO;
import com.snap.cade.dto.Dtos.MateriaPrimaRequest;
import com.snap.cade.dto.Dtos.PrecioHistDTO;
import com.snap.cade.service.MateriaPrimaService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Las materias primas son datos de costo: solo ADMIN y COSTOS. */
@RestController
@RequestMapping("/api/materias-primas")
@PreAuthorize("hasAnyRole('ADMIN','COSTOS')")
public class MateriaPrimaController {

    private final MateriaPrimaService service;

    public MateriaPrimaController(MateriaPrimaService service) {
        this.service = service;
    }

    @GetMapping
    public List<MateriaPrimaDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public MateriaPrimaDTO obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/{id}/historial")
    public List<PrecioHistDTO> historial(@PathVariable Long id) {
        return service.historial(id);
    }

    @PostMapping
    public MateriaPrimaDTO crear(@RequestBody MateriaPrimaRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{id}")
    public MateriaPrimaDTO actualizar(@PathVariable Long id, @RequestBody MateriaPrimaRequest req) {
        return service.actualizar(id, req);
    }
}
