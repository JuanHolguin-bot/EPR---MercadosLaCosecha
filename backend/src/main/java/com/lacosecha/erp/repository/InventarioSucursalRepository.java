package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.InventarioSucursal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventarioSucursalRepository extends JpaRepository<InventarioSucursal, Long> {
    Optional<InventarioSucursal> findBySucursalIdAndProductoId(Long sucursalId, Long productoId);

    @EntityGraph(attributePaths = {"sucursal", "producto", "producto.categoria"})
    List<InventarioSucursal> findAllByOrderBySucursalNombreAscProductoNombreAsc();

    @EntityGraph(attributePaths = {"sucursal", "producto", "producto.categoria"})
    List<InventarioSucursal> findBySucursalId(Long sucursalId);

    @EntityGraph(attributePaths = {"sucursal", "producto", "producto.categoria"})
    List<InventarioSucursal> findByProductoCategoriaId(Long categoriaId);

    @EntityGraph(attributePaths = {"sucursal", "producto", "producto.categoria"})
    List<InventarioSucursal> findBySucursalIdAndProductoCategoriaId(Long sucursalId, Long categoriaId);

    boolean existsByProductoId(Long productoId);
}
