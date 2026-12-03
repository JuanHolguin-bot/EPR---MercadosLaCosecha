package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.TrasladoSucursal;
import com.lacosecha.erp.model.enums.EstadoTraslado;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TrasladoSucursalRepository extends JpaRepository<TrasladoSucursal, Long> {
    @EntityGraph(attributePaths = {"sucursalOrigen", "sucursalDestino", "usuarioSolicita", "usuarioAutoriza", "detalles", "detalles.producto"})
    List<TrasladoSucursal> findAllByOrderByFechaSolicitudDesc();

    @EntityGraph(attributePaths = {"sucursalOrigen", "sucursalDestino", "usuarioSolicita", "usuarioAutoriza", "detalles", "detalles.producto"})
    List<TrasladoSucursal> findBySucursalOrigenIdOrSucursalDestinoIdOrderByFechaSolicitudDesc(Long sucursalOrigenId, Long sucursalDestinoId);

    @EntityGraph(attributePaths = {"sucursalOrigen", "sucursalDestino", "usuarioSolicita", "usuarioAutoriza", "detalles", "detalles.producto"})
    List<TrasladoSucursal> findByEstadoOrderByFechaSolicitudDesc(EstadoTraslado estado);

    @EntityGraph(attributePaths = {"sucursalOrigen", "sucursalDestino", "usuarioSolicita", "usuarioAutoriza", "detalles", "detalles.producto"})
    Optional<TrasladoSucursal> findWithDetallesById(Long id);
}
