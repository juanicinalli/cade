package com.snap.cade.repo;

import com.snap.cade.domain.ImportacionLista;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ImportacionListaRepository extends JpaRepository<ImportacionLista, Long> {
    List<ImportacionLista> findTop50ByOrderByFechaDesc();
}
