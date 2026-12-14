package com.snap.cade.repo;

import com.snap.cade.domain.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {
    List<Proveedor> findAllByOrderByRazonSocialAsc();
}
