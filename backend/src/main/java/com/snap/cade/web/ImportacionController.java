package com.snap.cade.web;

import com.snap.cade.domain.ImportacionLista;
import com.snap.cade.dto.Dtos.PreviewImportacionDTO;
import com.snap.cade.dto.Dtos.ResultadoImportacionDTO;
import com.snap.cade.service.ImportacionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/importaciones")
@PreAuthorize("hasAnyRole('ADMIN','COSTOS')")
public class ImportacionController {

    private final ImportacionService service;

    public ImportacionController(ImportacionService service) {
        this.service = service;
    }

    @GetMapping
    public List<ImportacionLista> recientes() {
        return service.recientes();
    }

    /** Vista previa: no modifica nada. */
    @PostMapping("/preview")
    public PreviewImportacionDTO preview(@RequestParam Long proveedorId, @RequestParam("archivo") MultipartFile archivo) {
        return service.previsualizar(proveedorId, archivo);
    }

    /** Aplica los precios, deja historial y recalcula los equipos. */
    @PostMapping("/confirmar")
    public ResultadoImportacionDTO confirmar(@RequestParam Long proveedorId, @RequestParam("archivo") MultipartFile archivo) {
        return service.confirmar(proveedorId, archivo);
    }
}
