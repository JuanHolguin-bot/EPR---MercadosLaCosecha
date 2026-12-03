package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.SesionCaja;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SesionCajaRepository extends JpaRepository<SesionCaja, Long> {
    Optional<SesionCaja> findByUsuarioCajeroIdAndFechaCierreIsNull(Long usuarioCajeroId);
    List<SesionCaja> findBySucursalId(Long sucursalId);
}
