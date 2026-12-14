package com.snap.cade.repo;

import com.snap.cade.domain.EquipoComponente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface EquipoComponenteRepository extends JpaRepository<EquipoComponente, Long> {
    List<EquipoComponente> findByEquipoId(Long equipoId);

    /** Cantidad de equipos distintos que usa cada materia prima: [materiaPrimaId, cantidad]. */
    @Query("select c.materiaPrima.id, count(distinct c.equipo.id) from EquipoComponente c group by c.materiaPrima.id")
    List<Object[]> contarEquiposPorMateriaPrima();
}
