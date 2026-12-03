package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.DetalleTraslado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DetalleTrasladoRepository extends JpaRepository<DetalleTraslado, Long> {
    List<DetalleTraslado> findByTrasladoId(Long trasladoId);
}
