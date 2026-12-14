package com.snap.cade.web;

import com.snap.cade.domain.Auditoria;
import com.snap.cade.service.AuditoriaService;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auditoria")
@PreAuthorize("hasRole('ADMIN')")
public class AuditoriaController {

    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    @GetMapping
    public Page<Auditoria> buscar(@RequestParam(required = false) String usuario,
                                  @RequestParam(required = false) String accion,
                                  @RequestParam(defaultValue = "0") int pagina,
                                  @RequestParam(defaultValue = "50") int tamanio) {
        return service.buscar(usuario, accion, pagina, tamanio);
    }

    @GetMapping("/acciones")
    public List<String> acciones() {
        return service.acciones();
    }
}
