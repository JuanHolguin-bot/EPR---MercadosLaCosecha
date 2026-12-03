package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.TrasladoSucursal;
import com.lacosecha.erp.model.enums.EstadoTraslado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrasladoSucursalRepository extends JpaRepository<TrasladoSucursal, Long> {
    List<TrasladoSucursal> findBySucursalOrigenIdOrSucursalDestinoId(Long sucursalOrigenId, Long sucursalDestinoId);
    List<TrasladoSucursal> findByEstado(EstadoTraslado estado);
}
