package com.snap.cade.web;

import com.snap.cade.domain.Rol;
import com.snap.cade.dto.ClaveRequest;
import com.snap.cade.dto.UsuarioDTO;
import com.snap.cade.repo.RolRepository;
import com.snap.cade.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

/** ABM de usuarios y consulta de roles. Todo el controlador esta restringido a ADMIN (ver SecurityConfig). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final RolRepository roles;

    public UsuarioController(UsuarioService usuarioService, RolRepository roles) {
        this.usuarioService = usuarioService;
        this.roles = roles;
    }

    @GetMapping
    public List<UsuarioDTO> listar() {
        return usuarioService.listar().stream().map(UsuarioDTO::from).toList();
    }

    @GetMapping("/{id}")
    public UsuarioDTO obtener(@PathVariable Long id) {
        return UsuarioDTO.from(usuarioService.obtener(id));
    }

    @GetMapping("/roles")
    public List<Rol> roles() {
        return roles.findAll();
    }

    @PutMapping("/{id}/roles")
    public UsuarioDTO actualizarRoles(@PathVariable Long id, @RequestBody Set<String> nombresRoles) {
        return UsuarioDTO.from(usuarioService.actualizarRoles(id, nombresRoles));
    }

    @PutMapping("/{id}/estado")
    public UsuarioDTO cambiarEstado(@PathVariable Long id, @RequestParam boolean activo) {
        return UsuarioDTO.from(usuarioService.cambiarEstado(id, activo));
    }

    /** Un ADMIN define una clave nueva para otro usuario (no para si mismo). Cierra las sesiones de ese usuario. */
    @PutMapping("/{id}/clave")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> restablecerClave(@PathVariable Long id,
                                                 @Valid @RequestBody ClaveRequest req,
                                                 Authentication auth) {
        usuarioService.restablecerClaveComoAdmin(id, req.password(), auth.getName());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
