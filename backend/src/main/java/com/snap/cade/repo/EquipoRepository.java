package com.snap.cade.repo;

import com.snap.cade.domain.Equipo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {
    List<Equipo> findAllByOrderByNombreAsc();
    boolean existsByCodigo(String codigo);

    /** Equipos que usan al menos una de esas materias primas (para recalcular en cascada). */
    @Query("select distinct c.equipo from EquipoComponente c where c.materiaPrima.id in :mpIds")
    List<Equipo> findUsandoMateriasPrimas(@Param("mpIds") Collection<Long> mpIds);
}
