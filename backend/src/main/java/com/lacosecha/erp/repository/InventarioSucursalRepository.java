package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.InventarioSucursal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventarioSucursalRepository extends JpaRepository<InventarioSucursal, Long> {
    Optional<InventarioSucursal> findBySucursalIdAndProductoId(Long sucursalId, Long productoId);
    List<InventarioSucursal> findBySucursalId(Long sucursalId);
}
