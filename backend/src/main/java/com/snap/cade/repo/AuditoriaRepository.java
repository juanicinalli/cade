package com.snap.cade.repo;

import com.snap.cade.domain.Auditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {
    Page<Auditoria> findAllByOrderByFechaDesc(Pageable pageable);
    Page<Auditoria> findByUsuarioOrderByFechaDesc(String usuario, Pageable pageable);
    Page<Auditoria> findByAccionOrderByFechaDesc(String accion, Pageable pageable);
    Page<Auditoria> findByUsuarioAndAccionOrderByFechaDesc(String usuario, String accion, Pageable pageable);

    @Query("select distinct a.accion from Auditoria a order by a.accion")
    List<String> acciones();
}
