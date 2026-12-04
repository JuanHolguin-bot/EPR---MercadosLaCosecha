package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {
    Optional<Proveedor> findByNit(String nit);

    boolean existsByNit(String nit);

    List<Proveedor> findAllByOrderByRazonSocialAsc();

    List<Proveedor> findByRazonSocialContainingIgnoreCaseOrNitContainingIgnoreCaseOrderByRazonSocialAsc(
            String razonSocial, String nit);
}
