package com.snap.cade.repo;

import com.snap.cade.domain.PrecioHistorial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PrecioHistorialRepository extends JpaRepository<PrecioHistorial, Long> {
    List<PrecioHistorial> findByMateriaPrimaIdOrderByFechaDesc(Long materiaPrimaId);
}
