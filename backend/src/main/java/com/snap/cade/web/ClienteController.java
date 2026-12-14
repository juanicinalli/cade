package com.snap.cade.web;

import com.snap.cade.domain.Cliente;
import com.snap.cade.repo.ClienteRepository;
import com.snap.cade.service.AuditoriaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteRepository repo;
    private final AuditoriaService auditoria;

    public ClienteController(ClienteRepository repo, AuditoriaService auditoria) {
        this.repo = repo;
        this.auditoria = auditoria;
    }

    @GetMapping
    public List<Cliente> listar() {
        return repo.findAllByOrderByRazonSocialAsc();
    }

    @GetMapping("/{id}")
    public Cliente obtener(@PathVariable Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el cliente"));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMERCIAL')")
    @Transactional
    public Cliente crear(@RequestBody Cliente c) {
        validar(c);
        c.setId(null);
        c.setCreatedAt(LocalDateTime.now());
        Cliente g = repo.save(c);
        auditoria.registrar("ALTA_CLIENTE", "cliente", g.getId(), g.getRazonSocial());
        return g;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COMERCIAL')")
    @Transactional
    public Cliente actualizar(@PathVariable Long id, @RequestBody Cliente c) {
        Cliente actual = obtener(id);
        validar(c);
        c.setId(id);
        c.setCreatedAt(actual.getCreatedAt());
        Cliente g = repo.save(c);
        auditoria.registrar("EDICION_CLIENTE", "cliente", id, g.getRazonSocial());
        return g;
    }

    private static void validar(Cliente c) {
        if (c.getRazonSocial() == null || c.getRazonSocial().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta la razon social");
        if (c.getCuit() != null && !c.getCuit().isBlank() && !c.getCuit().matches("\\d{2}-?\\d{8}-?\\d"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El CUIT no tiene un formato valido (XX-XXXXXXXX-X)");
        if (c.getMoneda() == null) c.setMoneda("USD");
        if (c.getDescuentoPct() == null) c.setDescuentoPct(java.math.BigDecimal.ZERO);
    }
}
