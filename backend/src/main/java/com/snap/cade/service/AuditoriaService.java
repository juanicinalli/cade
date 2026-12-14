package com.snap.cade.service;

import com.snap.cade.domain.Auditoria;
import com.snap.cade.repo.AuditoriaRepository;
import com.snap.cade.security.Permisos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Registro de cada accion de cada usuario (quien, que, cuando, y el detalle del cambio). */
@Service
public class AuditoriaService {

    private final AuditoriaRepository repo;

    public AuditoriaService(AuditoriaRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void registrar(String accion, String entidad, Long entidadId, String detalle) {
        Auditoria a = new Auditoria();
        a.setFecha(LocalDateTime.now());
        a.setUsuario(Permisos.usuarioActual());
        a.setAccion(accion);
        a.setEntidad(entidad);
        a.setEntidadId(entidadId);
        a.setDetalle(detalle);
        repo.save(a);
    }

    public Page<Auditoria> buscar(String usuario, String accion, int pagina, int tamanio) {
        PageRequest p = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamanio, 1), 200));
        boolean u = usuario != null && !usuario.isBlank();
        boolean a = accion != null && !accion.isBlank();
        if (u && a) return repo.findByUsuarioAndAccionOrderByFechaDesc(usuario, accion, p);
        if (u) return repo.findByUsuarioOrderByFechaDesc(usuario, p);
        if (a) return repo.findByAccionOrderByFechaDesc(accion, p);
        return repo.findAllByOrderByFechaDesc(p);
    }

    public List<String> acciones() {
        return repo.acciones();
    }
}
