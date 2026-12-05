package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.Pago;
import com.lacosecha.erp.model.enums.EstadoPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PagoRepository extends JpaRepository<Pago, Long> {
    List<Pago> findByVentaId(Long ventaId);

    List<Pago> findByVentaSesionCajaIdAndEstado(Long sesionCajaId, EstadoPago estado);
}
