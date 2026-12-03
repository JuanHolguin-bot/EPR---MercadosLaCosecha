package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Long> {
    Optional<Venta> findBySucursalIdAndNumeroFactura(Long sucursalId, String numeroFactura);
    List<Venta> findBySucursalId(Long sucursalId);
    List<Venta> findBySesionCajaId(Long sesionCajaId);
}
