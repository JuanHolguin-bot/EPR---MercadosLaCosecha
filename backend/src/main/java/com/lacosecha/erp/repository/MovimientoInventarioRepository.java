package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {
    List<MovimientoInventario> findByInventarioSucursalIdOrderByFechaHoraDesc(Long inventarioSucursalId);
}
