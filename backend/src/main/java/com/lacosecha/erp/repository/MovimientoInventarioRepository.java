package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.MovimientoInventario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {
    @EntityGraph(attributePaths = {"inventarioSucursal", "inventarioSucursal.sucursal", "inventarioSucursal.producto", "usuario"})
    List<MovimientoInventario> findAllByOrderByFechaHoraDesc();

    @EntityGraph(attributePaths = {"inventarioSucursal", "inventarioSucursal.sucursal", "inventarioSucursal.producto", "usuario"})
    List<MovimientoInventario> findByInventarioSucursalSucursalIdOrderByFechaHoraDesc(Long sucursalId);

    @EntityGraph(attributePaths = {"inventarioSucursal", "inventarioSucursal.sucursal", "inventarioSucursal.producto", "usuario"})
    List<MovimientoInventario> findByInventarioSucursalIdOrderByFechaHoraDesc(Long inventarioSucursalId);
}
