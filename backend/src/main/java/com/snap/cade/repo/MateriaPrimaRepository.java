package com.snap.cade.repo;

import com.snap.cade.domain.MateriaPrima;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MateriaPrimaRepository extends JpaRepository<MateriaPrima, Long> {
    List<MateriaPrima> findAllByOrderByCodigoAsc();
    List<MateriaPrima> findByProveedorId(Long proveedorId);
    Optional<MateriaPrima> findByCodigo(String codigo);
    boolean existsByCodigo(String codigo);
}
