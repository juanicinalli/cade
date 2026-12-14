package com.snap.cade.web;

import com.snap.cade.domain.Equipo;
import com.snap.cade.dto.Dtos.CostoHistDTO;
import com.snap.cade.dto.Dtos.EquipoDTO;
import com.snap.cade.dto.Dtos.EquipoRequest;
import com.snap.cade.service.EquipoService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

/** Todos ven el catalogo de equipos con su precio de venta; costos y detalle solo ADMIN y COSTOS. */
@RestController
@RequestMapping("/api/equipos")
public class EquipoController {

    private final EquipoService service;

    public EquipoController(EquipoService service) {
        this.service = service;
    }

    @GetMapping
    public List<EquipoDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public EquipoDTO obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @GetMapping("/{id}/historial")
    public List<CostoHistDTO> historial(@PathVariable Long id) {
        return service.historial(id);
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id) {
        Equipo e = service.buscar(id);
        if (e.getFoto() == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El equipo no tiene foto");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(e.getFotoTipo() == null ? "image/jpeg" : e.getFotoTipo()))
                .cacheControl(CacheControl.noCache())
                .body(e.getFoto());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COSTOS')")
    public EquipoDTO crear(@RequestBody EquipoRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COSTOS')")
    public EquipoDTO actualizar(@PathVariable Long id, @RequestBody EquipoRequest req) {
        return service.actualizar(id, req);
    }

    @PostMapping("/{id}/duplicar")
    @PreAuthorize("hasAnyRole('ADMIN','COSTOS')")
    public EquipoDTO duplicar(@PathVariable Long id) {
        return service.duplicar(id);
    }

    @PutMapping("/{id}/foto")
    @PreAuthorize("hasAnyRole('ADMIN','COSTOS')")
    public void subirFoto(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) throws IOException {
        if (archivo.getSize() > 5 * 1024 * 1024)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La foto no puede superar 5 MB");
        service.guardarFoto(id, archivo.getBytes(), archivo.getContentType());
    }
}
