package com.snap.cade.repo;

import com.snap.cade.domain.CostoHistorial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CostoHistorialRepository extends JpaRepository<CostoHistorial, Long> {
    List<CostoHistorial> findTop24ByEquipoIdOrderByFechaDesc(Long equipoId);
}
