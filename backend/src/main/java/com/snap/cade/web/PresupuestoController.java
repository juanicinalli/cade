package com.snap.cade.web;

import com.snap.cade.dto.Dtos.PresupuestoDTO;
import com.snap.cade.dto.Dtos.PresupuestoRequest;
import com.snap.cade.service.AuditoriaService;
import com.snap.cade.service.PdfService;
import com.snap.cade.service.PresupuestoService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/presupuestos")
public class PresupuestoController {

    private final PresupuestoService service;
    private final PdfService pdf;
    private final AuditoriaService auditoria;

    public PresupuestoController(PresupuestoService service, PdfService pdf, AuditoriaService auditoria) {
        this.service = service;
        this.pdf = pdf;
        this.auditoria = auditoria;
    }

    @GetMapping
    public List<PresupuestoDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public PresupuestoDTO obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMERCIAL')")
    public PresupuestoDTO crear(@RequestBody PresupuestoRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('ADMIN','COMERCIAL')")
    public PresupuestoDTO estado(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return service.cambiarEstado(id, body.get("estado"));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        byte[] contenido = pdf.generar(id);
        PresupuestoDTO p = service.obtener(id);
        auditoria.registrar("DESCARGA_PDF", "presupuesto", id, p.numero() + " - " + p.cliente());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("Presupuesto-CADE-" + p.numero() + ".pdf").build().toString())
                .body(contenido);
    }
}
